package dev.joyfin.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joyfin.ui.components.ArtworkText as Text
import dev.joyfin.data.Person
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.model.ArtworkSource
import dev.joyfin.ui.theme.MotionTokens
import dev.joyfin.ui.theme.Palette

@Composable
fun PeopleRail(
    people: List<Person>,
    images: ArtworkSource,
    onOpen: (Person) -> Unit,
    state: LazyListState = rememberLazyListState(),
    compact: Boolean = false,
    itemFocus: @Composable (Person) -> Modifier = {
        Modifier.focusTarget("person:${it.id}:${it.name}")
    },
) {
    if (people.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp)) {
        SectionTitle("演员与主创", Modifier.padding(horizontal = LocalDeviceLayout.current.gutter))
        LazyRow(
            modifier = Modifier.stableRailViewport(),
            state = state,
            contentPadding = PaddingValues(horizontal = LocalDeviceLayout.current.gutter),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(people, key = { "${it.id}:${it.name}:${it.role}" }) { person ->
                val tv = LocalDeviceLayout.current.television
                FocusSurface(
                    { onOpen(person) },
                    itemFocus(person)
                        .padding(vertical = MotionTokens.PeopleCardVerticalReserve)
                        .width(if (compact) 200.dp else 104.dp),
                    transparent = true,
                ) {
                    val portrait: @Composable () -> Unit = {
                        Artwork(
                            images.person(person),
                            images,
                            Modifier.size(if (compact) 56.dp else 88.dp)
                                .clip(CircleShape),
                            person.name.take(1),
                        )
                    }
                    val labels: @Composable () -> Unit = {
                        RailTextSlot(MediaCardLayout.TitleSlot) {
                            Text(
                                person.name,
                                color = Palette.Text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 22.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        RailTextSlot(MediaCardLayout.SubtitleSlot) {
                            Caption(
                                if (person.role.isNotBlank()) "饰 ${person.role}"
                                else
                                    when (person.type) {
                                        "Director" -> "导演"
                                        "Actor" -> "演员"
                                        "Writer" -> "编剧"
                                        else -> person.type
                                    },
                                maxLines = 1,
                            )
                        }
                    }
                    if (compact) Row(Modifier.padding(5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        portrait()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { labels() }
                    } else Column(Modifier.padding(5.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        portrait()
                        labels()
                    }
                }
            }
        }
    }
}
