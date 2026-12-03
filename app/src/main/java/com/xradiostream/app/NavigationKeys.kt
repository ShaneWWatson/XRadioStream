package com.xradiostream.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

@Serializable data class Setup(val isInitialSetup: Boolean = true) : NavKey
