package id.my.cryptbrn.edgeflow.ui.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.ui.components.PageTopBar
import id.my.cryptbrn.edgeflow.ui.components.SectionTitle
import id.my.cryptbrn.edgeflow.LOG_TAG
import id.my.cryptbrn.edgeflow.ui.components.openSettings

@Composable
fun AboutScreen(onBack: () -> Unit, viewModel: AboutViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember {
        versionOf(context)
    }
    val icon = remember {
        iconPainterOf(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            PageTopBar(title = R.string.about_title, onBack = onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Image(painter = icon, contentDescription = null, modifier = Modifier.size(88.dp))
            }
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.about_version, version.name, version.code),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_tagline),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            SectionTitle(R.string.about_how_title)
            for (line in HOW_IT_WORKS) {
                BulletLine(stringResource(line))
            }

            SectionTitle(R.string.about_permission_title)
            var permissionText = R.string.about_permission_ok
            var permissionColor = MaterialTheme.colorScheme.onSurfaceVariant
            if (uiState.serviceEnabled == false) {
                permissionText = R.string.about_permission_missing
                permissionColor = MaterialTheme.colorScheme.error
            }
            Text(
                stringResource(permissionText),
                style = MaterialTheme.typography.bodyMedium,
                color = permissionColor,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    context.openSettings(viewModel.serviceSettingsIntent())
                },
            ) {
                Text(stringResource(R.string.about_open_settings))
            }

            SectionTitle(R.string.about_developer_title)
            Text(
                stringResource(R.string.about_developer_name, stringResource(R.string.developer_name)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextLink(
                url = stringResource(R.string.developer_website),
                label = stringResource(R.string.developer_website_label),
            )

            SectionTitle(R.string.about_source_title)
            TextLink(
                url = stringResource(R.string.source_url),
                label = stringResource(R.string.source_url_label),
            )

            SectionTitle(R.string.about_credit_title)
            Text(
                stringResource(R.string.about_credit_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextLink(
                url = stringResource(R.string.original_url),
                label = stringResource(R.string.original_url_label),
            )

            SectionTitle(R.string.about_license_title)
            Text(
                stringResource(R.string.about_license_name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextLink(
                url = stringResource(R.string.license_url),
                label = stringResource(R.string.license_url_label),
            )
        }
    }
}

private data class Version(val name: String, val code: Int)

@Suppress("DEPRECATION")
private fun versionOf(context: Context): Version {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return Version(info.versionName.orEmpty(), info.versionCode)
}

private fun iconPainterOf(context: Context): BitmapPainter? {
    val size = context.resources.getDimensionPixelSize(android.R.dimen.app_icon_size) * 2
    try {
        val drawable = context.packageManager.getApplicationIcon(context.packageName)
        val bitmap = drawable.toBitmap(size, size)
        return BitmapPainter(bitmap.asImageBitmap())
    } catch (e: Exception) {
        return null
    }
}

@Composable
private fun TextLink(url: String, label: String) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val link = remember(url, label, primary) {
        buildAnnotatedString {
            withLink(
                LinkAnnotation.Url(
                    url = url,
                    styles = TextLinkStyles(style = SpanStyle(color = primary)),
                    linkInteractionListener = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (e: Exception) {
                            Log.d(LOG_TAG, "Could not open $url")
                        }
                    },
                )
            ) {
                append(label)
            }
        }
    }
    Text(link, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun BulletLine(text: String) {
    Row(Modifier.fillMaxWidth()) {
        Text("\u2022", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

private val HOW_IT_WORKS = listOf(R.string.about_how_1, R.string.about_how_2, R.string.about_how_3, R.string.about_how_4)
