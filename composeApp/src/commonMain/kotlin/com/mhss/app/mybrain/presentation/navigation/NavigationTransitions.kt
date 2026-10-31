package com.mhss.app.mybrain.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import com.mhss.app.ui.navigation.Screen

private const val SLIDE_ANIMATION_DURATION_MILLIS = 300
private const val FADE_ANIMATION_DURATION_MILLIS = 700

private enum class NavigationAnimation { Horizontal, Vertical, Fade }

private object NavigationAnimationKey : NavMetadataKey<NavigationAnimation>

internal val mainTransitions = metadata {
    put(NavigationAnimationKey, NavigationAnimation.Fade)
}

internal val searchTransitions = metadata {
    put(NavigationAnimationKey, NavigationAnimation.Vertical)
}

internal fun AnimatedContentTransitionScope<Scene<Screen>>.navigationTransition(): ContentTransform {
    val exitAnimation = initialState.entries.last().metadata[NavigationAnimationKey]
        ?: NavigationAnimation.Horizontal
    val enterAnimation = targetState.entries.last().metadata[NavigationAnimationKey]
        ?: NavigationAnimation.Horizontal
    return enterAnimation.enterTransition() togetherWith exitAnimation.exitTransition()
}

private fun NavigationAnimation.enterTransition() = when (this) {
    NavigationAnimation.Fade -> fadeIn(tween(FADE_ANIMATION_DURATION_MILLIS))
    NavigationAnimation.Vertical -> slideInVertically(
        initialOffsetY = { it },
        animationSpec = tween(SLIDE_ANIMATION_DURATION_MILLIS),
    )
    NavigationAnimation.Horizontal -> slideInHorizontally(
        initialOffsetX = { it },
        animationSpec = tween(SLIDE_ANIMATION_DURATION_MILLIS),
    )
}

private fun NavigationAnimation.exitTransition() = when (this) {
    NavigationAnimation.Fade -> fadeOut(tween(FADE_ANIMATION_DURATION_MILLIS))
    NavigationAnimation.Vertical -> slideOutVertically(
        targetOffsetY = { it },
        animationSpec = tween(SLIDE_ANIMATION_DURATION_MILLIS),
    )
    NavigationAnimation.Horizontal -> slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = tween(SLIDE_ANIMATION_DURATION_MILLIS),
    )
}
