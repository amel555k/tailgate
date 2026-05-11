package com.amko.tailgate.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf

object ThemeManager {
    var currentDistro = mutableStateOf("default")
    var themeApplied = mutableStateOf(false)

    fun applyDistro(distro: String) {
        currentDistro.value = distro.lowercase()
    }

    fun getPrimaryColor() = when (currentDistro.value) {
        "arch" -> ArchPrimary
        "ubuntu" -> UbuntuPrimary
        "fedora" -> FedoraPrimary
        "debian" -> DebianPrimary
        else -> DefaultPrimary
    }

    fun getSecondaryColor() = when (currentDistro.value) {
        "arch" -> ArchSecondary
        "ubuntu" -> UbuntuSecondary
        "fedora" -> FedoraSecondary
        "debian" -> DebianSecondary
        else -> DefaultSecondary
    }

    fun getBgColor() = when (currentDistro.value) {
        "arch" -> ArchBg
        "ubuntu" -> UbuntuBg
        "fedora" -> FedoraBg
        "debian" -> DebianBg
        else -> DefaultBg
    }
}