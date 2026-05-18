/*
 * Copyright (C) 2021 Chaldeaprjkt
 *               2022 crDroid Android Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package io.chaldeaprjkt.gamespace.data

import androidx.annotation.Keep
import java.io.File

/**
 * Captures CPU cpufreq + KGSL sysfs state, applies an in-session maximum-frequency lock,
 * and restores from the captured snapshot on session end.
 */
object SessionHardwareFreq {

    private const val CPU_SYS = "/sys/devices/system/cpu"
    private const val KGSL = "/sys/class/kgsl/kgsl-3d0"

    @Keep
    data class CpuPolicySnapshot(
        val policyPath: String,
        val governor: String?,
        val scalingMinFreq: String?,
        val scalingMaxFreq: String?,
    )

    @Keep
    data class GpuKgslSnapshot(
        val minPwrlevel: String?,
        val maxPwrlevel: String?,
        val thermalPwrlevel: String?,
        val pwrscale: String?,
    )

    @Keep
    data class HardwareFreqSnapshot(
        val cpuPolicies: List<CpuPolicySnapshot>? = emptyList(),
        val gpu: GpuKgslSnapshot? = null,
    )

    fun capturePreLockSnapshot(): HardwareFreqSnapshot {
        val cpu = enumerateCpufreqDirs().mapNotNull { dir ->
            val gov = readTrimmed(File(dir, "scaling_governor"))
            val minf = readTrimmed(File(dir, "scaling_min_freq"))
            val maxf = readTrimmed(File(dir, "scaling_max_freq"))
            if (gov == null && minf == null && maxf == null) null
            else CpuPolicySnapshot(dir.canonicalPath, gov, minf, maxf)
        }
        val gpuDir = File(KGSL)
        val gpu = if (gpuDir.isDirectory) {
            GpuKgslSnapshot(
                minPwrlevel = readTrimmed(File(gpuDir, "min_pwrlevel")),
                maxPwrlevel = readTrimmed(File(gpuDir, "max_pwrlevel")),
                thermalPwrlevel = readTrimmed(File(gpuDir, "thermal_pwrlevel")),
                pwrscale = readTrimmed(File(gpuDir, "pwrscale")),
            )
        } else {
            null
        }
        return HardwareFreqSnapshot(cpuPolicies = cpu, gpu = gpu)
    }

    fun applyMaxLock(snapshot: HardwareFreqSnapshot) {
        lockCpuMax(snapshot.cpuPolicies.orEmpty())
        snapshot.gpu?.let { lockGpuMax() }
    }

    fun restore(snapshot: HardwareFreqSnapshot) {
        snapshot.gpu?.let { restoreGpu(it) }
        restoreCpu(snapshot.cpuPolicies.orEmpty())
    }

    private fun enumerateCpufreqDirs(): List<File> {
        val cpufreqRoot = File(CPU_SYS, "cpufreq")
        if (cpufreqRoot.isDirectory) {
            val policies = cpufreqRoot.listFiles()
                ?.filter { it.isDirectory && it.name.startsWith("policy") }
                ?.sortedBy { it.name.removePrefix("policy").toIntOrNull() ?: 0 }
            if (!policies.isNullOrEmpty()) return policies
        }
        val root = File(CPU_SYS)
        return root.listFiles()
            ?.filter { it.isDirectory && it.name.matches(Regex("cpu\\d+")) }
            ?.mapNotNull { cpu ->
                val cpufreq = File(cpu, "cpufreq")
                if (cpufreq.isDirectory) cpufreq else null
            }
            ?.distinctBy { it.canonicalPath }
            .orEmpty()
    }

    private fun lockCpuMax(policies: List<CpuPolicySnapshot>) {
        for (p in policies) {
            val dir = File(p.policyPath)
            val maxHz = readTrimmed(File(dir, "cpuinfo_max_freq")) ?: continue
            val avail = readTrimmed(File(dir, "scaling_available_governors"))
            if (avail != null && avail.split(Regex("\\s+")).contains("performance")) {
                writeSysfs(File(dir, "scaling_governor"), "performance")
            } else {
                writeSysfs(File(dir, "scaling_max_freq"), maxHz)
                writeSysfs(File(dir, "scaling_min_freq"), maxHz)
            }
        }
    }

    private fun restoreCpu(policies: List<CpuPolicySnapshot>) {
        for (p in policies) {
            val dir = File(p.policyPath)
            val minHz = p.scalingMinFreq?.toLongOrNull()
            val maxHz = p.scalingMaxFreq?.toLongOrNull()
            val infoMax = readTrimmed(File(dir, "cpuinfo_max_freq"))?.toLongOrNull()
            if (infoMax != null) {
                writeSysfs(File(dir, "scaling_max_freq"), infoMax.toString())
            }
            if (minHz != null) writeSysfs(File(dir, "scaling_min_freq"), minHz.toString())
            if (maxHz != null) writeSysfs(File(dir, "scaling_max_freq"), maxHz.toString())
            p.governor?.let { writeSysfs(File(dir, "scaling_governor"), it) }
        }
    }

    private fun lockGpuMax() {
        val dir = File(KGSL)
        if (!dir.isDirectory) return
        val maxMhz = parseMaxMhzFromFreqTable(dir) ?: parseMaxMhzFromGpuAvailable(dir) ?: return
        writeSysfs(File(dir, "pwrscale"), "0")
        writeSysfs(File(dir, "thermal_pwrlevel"), "0")
        writeSysfs(File(dir, "max_pwrlevel"), "0")
        writeSysfs(File(dir, "min_pwrlevel"), "0")
        writeSysfs(File(dir, "min_clock_mhz"), maxMhz.toString())
    }

    private fun restoreGpu(s: GpuKgslSnapshot) {
        val dir = File(KGSL)
        if (!dir.isDirectory) return
        s.maxPwrlevel?.let { writeSysfs(File(dir, "max_pwrlevel"), it) }
        s.minPwrlevel?.let { writeSysfs(File(dir, "min_pwrlevel"), it) }
        s.thermalPwrlevel?.let { writeSysfs(File(dir, "thermal_pwrlevel"), it) }
        s.pwrscale?.let { writeSysfs(File(dir, "pwrscale"), it) }
    }

    private fun parseMaxMhzFromFreqTable(dir: File): Int? {
        val raw = readTrimmed(File(dir, "freq_table_mhz")) ?: return null
        return raw.split(Regex("\\s+"))
            .mapNotNull { it.toIntOrNull() }
            .maxOrNull()
    }

    private fun parseMaxMhzFromGpuAvailable(dir: File): Int? {
        val raw = readTrimmed(File(dir, "gpu_available_frequencies")) ?: return null
        val maxHz = raw.split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }.maxOrNull() ?: return null
        return (maxHz / 1_000_000L).toInt()
    }

    private fun readTrimmed(f: File): String? = try {
        f.readText().trim().takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }

    private fun writeSysfs(f: File, value: String): Boolean = try {
        f.writeText(value)
        true
    } catch (_: Exception) {
        false
    }
}
