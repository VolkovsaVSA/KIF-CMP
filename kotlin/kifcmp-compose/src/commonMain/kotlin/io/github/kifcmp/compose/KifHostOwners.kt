package io.github.kifcmp.compose

import androidx.compose.runtime.Composable

/**
 * Gives the screen what the app host gives it: on iOS the test host has no LifecycleOwner and
 * no ViewModelStoreOwner (ComposeUIViewController provides them in the app), so a resumed
 * lifecycle and a ViewModel store are provided for the duration of the test. On Android the
 * test activity already provides both.
 */
@Composable
internal expect fun KifHostOwners(content: @Composable () -> Unit)
