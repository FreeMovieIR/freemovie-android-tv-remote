package ir.freemovie.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ir.freemovie.remote.R
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.RemoteQueueItemDto
import ir.freemovie.remote.data.RemoteTitleDto
import ir.freemovie.remote.ui.theme.FmColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    state: RemoteUiState,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelectTitle: (RemoteTitleDto) -> Unit,
    onDismissSheet: () -> Unit,
    onCastDetail: (RemoteTitleDto) -> Unit,
    onCastStream: (RemoteTitleDto, String, Int?, Int?) -> Unit,
    onAddToQueue: (RemoteQueueItemDto) -> Unit,
) {
    var query by remember { mutableStateOf("") }

    if (state.connection == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.discover_connect_first),
                style = MaterialTheme.typography.bodyLarge,
                color = FmColors.TextMuted,
            )
        }
        return
    }

    val showingSearch = query.trim().length >= 2
    val items = if (showingSearch) state.searchResults else state.trending

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.discover_title),
            style = MaterialTheme.typography.titleLarge,
            color = FmColors.TextPrimary,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                modifier = Modifier.weight(1f),
                value = query,
                onValueChange = {
                    query = it
                    if (it.trim().length >= 2) onSearch(it)
                },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.discover_search_hint), color = FmColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = FmColors.TextMuted) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FmColors.Accent,
                    unfocusedBorderColor = FmColors.Border,
                    focusedTextColor = FmColors.TextPrimary,
                    unfocusedTextColor = FmColors.TextPrimary,
                    focusedContainerColor = FmColors.SurfaceDeep,
                    unfocusedContainerColor = FmColors.SurfaceDeep,
                ),
                shape = RoundedCornerShape(14.dp),
            )
            if (!showingSearch) {
                OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(54.dp)) {
                    Text("تازه‌سازی")
                }
            }
        }

        if (!showingSearch) {
            Text(
                text = stringResource(R.string.discover_trending),
                style = MaterialTheme.typography.titleMedium,
                color = FmColors.AccentBright,
            )
        }

        if (state.catalogBusy && items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FmColors.Accent)
            }
        } else if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.discover_empty), color = FmColors.TextMuted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { "${it.type}:${it.tmdbId}" }) { item ->
                    PosterTile(item = item, onClick = { onSelectTitle(item) })
                }
            }
        }
    }

    val selected = state.selectedTitle
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissSheet,
            sheetState = sheetState,
            containerColor = FmColors.SurfaceDeep,
            contentColor = FmColors.TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(selected.title, style = MaterialTheme.typography.titleLarge, color = FmColors.TextPrimary)
                if (!selected.overview.isNullOrBlank()) {
                    Text(
                        text = selected.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FmColors.TextMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = { onCastDetail(selected) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Cast, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.discover_open_on_tv))
                }

                if (state.linksBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = FmColors.Accent)
                            Text(stringResource(R.string.discover_loading_links), color = FmColors.TextMuted)
                        }
                    }
                } else {
                    val linksBundle = state.selectedLinks
                    val movieLinks = linksBundle?.links.orEmpty()
                    val seasons = linksBundle?.seasons.orEmpty()

                    if (movieLinks.isNotEmpty()) {
                        movieLinks.forEach { link ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCastStream(selected, link.url, null, null) },
                                color = FmColors.Surface,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(link.quality.ifBlank { "Auto" }, style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
                                        if (!link.size.isNullOrBlank()) {
                                            Text(link.size, style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "+ صف",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FmColors.TextMuted,
                                            modifier = Modifier
                                                .clickable {
                                                    onAddToQueue(
                                                        RemoteQueueItemDto(
                                                            id = "${selected.type}:${selected.tmdbId}:${link.quality}",
                                                            type = selected.type,
                                                            tmdbId = selected.tmdbId,
                                                            title = "${selected.title} (${link.quality})",
                                                            url = link.url,
                                                            posterUrl = selected.posterUrl,
                                                        ),
                                                    )
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                        Text(stringResource(R.string.discover_play_on_tv), style = MaterialTheme.typography.labelLarge, color = FmColors.TextPrimary)
                                    }
                                }
                            }
                        }
                    } else if (seasons.isNotEmpty()) {
                        seasons.take(5).forEach { s ->
                            Text(
                                text = stringResource(R.string.discover_season, s.number),
                                style = MaterialTheme.typography.titleMedium,
                                color = FmColors.AccentBright,
                            )
                            s.episodes.take(12).forEach { ep ->
                                val epUrl = ep.links.firstOrNull()?.url
                                if (!epUrl.isNullOrBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onCastStream(selected, epUrl, s.number, ep.number) },
                                        color = FmColors.Surface,
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = ep.title.ifBlank { stringResource(R.string.discover_episode, ep.number) },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = FmColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(stringResource(R.string.discover_play_on_tv), style = MaterialTheme.typography.labelSmall, color = FmColors.AccentBright)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.discover_no_links),
                            style = MaterialTheme.typography.bodyMedium,
                            color = FmColors.TextMuted,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PosterTile(
    item: RemoteTitleDto,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(FmColors.Surface),
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelSmall,
            color = FmColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
