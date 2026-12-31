package com.armishinwn.obsimonet.presentation.main_screen.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.armishinwn.obsimonet.BuildConfig
import com.armishinwn.obsimonet.R
import com.armishinwn.obsimonet.common.Constants

@Composable
fun AboutCard(
    onOpenGuide: () -> Unit,
) {
    val context = LocalContext.current

    BasicCard(
        title = R.string.about_card_title,
        icon = Icons.Outlined.Info,
        trailing = {
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.about_card_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onOpenGuide,
                shape = RoundedCornerShape(50),
            ) {
                Text(stringResource(R.string.about_how_to_enable))
            }

            FilledTonalButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Constants.URL_GITHUB.toUri())
                    context.startActivity(intent)
                },
                shape = RoundedCornerShape(50),
            ) {
                Text(stringResource(R.string.about_github))
            }
        }
    }
}
