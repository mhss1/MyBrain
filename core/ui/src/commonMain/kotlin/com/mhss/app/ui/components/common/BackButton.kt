package com.mhss.app.ui.components.common

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.mhss.app.ui.Res
import com.mhss.app.ui.back
import com.mhss.app.ui.ic_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(Res.drawable.ic_back), stringResource(Res.string.back))
    }
}
