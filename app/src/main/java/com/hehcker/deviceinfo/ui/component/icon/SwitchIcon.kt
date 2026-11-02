package com.hehcker.deviceinfo.ui.component.icon

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.hehcker.deviceinfo.R

@Composable
fun SwitchIcon(targetState: Boolean) {
    Crossfade(
        targetState = targetState,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
    ) { enabled ->
        Icon(
            painter = painterResource(
                if (enabled) R.drawable.check_rounded else R.drawable.close_rounded,
            ),
            contentDescription = null,
            modifier = Modifier.size(SwitchDefaults.IconSize),
        )
    }
}