package io.github.agaruppa.minislauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.media.MediaPlaybackState
import io.github.agaruppa.minislauncher.ui.theme.OverlayInk
import io.github.agaruppa.minislauncher.ui.theme.OverlayInkDim
import io.github.agaruppa.minislauncher.ui.theme.WallpaperTextShadow
import io.github.agaruppa.minislauncher.ui.theme.OverlayCard
import io.github.agaruppa.minislauncher.ui.theme.OverlayCardStrong

@Composable
fun MediaPlayerWidget(
    state: MediaPlaybackState,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(22.dp)
    Row(
        // Whole card opens the app; the transport controls keep their own taps.
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OverlayCard)
            .border(1.dp, OverlayInk.copy(alpha = 0.14f), cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = OverlayInk.copy(alpha = 0.18f)),
                onClickLabel = stringResource(R.string.media_open_app),
                onClick = onOpenApp,
            )
            .padding(all = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val artShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(artShape)
                .background(OverlayCardStrong)
                .border(0.75.dp, OverlayInk.copy(alpha = 0.14f), artShape),
            contentAlignment = Alignment.Center,
        ) {
            if (state.artwork != null) {
                Image(
                    bitmap = state.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    tint = OverlayInkDim,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val textShadow = io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText.current.shadow
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    shadow = textShadow,
                ),
                fontWeight = FontWeight.SemiBold,
                color = OverlayInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = state.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        shadow = textShadow,
                    ),
                    color = OverlayInkDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaControlIcon(
                iconRes = R.drawable.ic_skip_previous,
                contentDescription = stringResource(R.string.media_previous),
                onClick = onPrevious,
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(OverlayInk.copy(alpha = 0.12f))
                    .border(1.35.dp, OverlayInk.copy(alpha = 0.88f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = OverlayInk.copy(alpha = 0.25f)),
                        onClick = onTogglePlayPause,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = stringResource(
                        if (state.isPlaying) R.string.media_pause else R.string.media_play
                    ),
                    tint = OverlayInk,
                    modifier = Modifier
                        .size(21.dp)
                        .offset(x = if (state.isPlaying) 0.dp else 1.dp),
                )
            }

            MediaControlIcon(
                iconRes = R.drawable.ic_skip_next,
                contentDescription = stringResource(R.string.media_next),
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun MediaControlIcon(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = OverlayInk.copy(alpha = 0.25f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = OverlayInk,
            modifier = Modifier.size(21.dp),
        )
    }
}
