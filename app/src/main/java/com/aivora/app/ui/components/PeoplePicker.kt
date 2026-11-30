package com.aivora.app.ui.components

import com.aivora.app.ui.icons.AppIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.key
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aivora.app.data.ChatRepository
import com.aivora.app.data.local.InMemoryPeopleStore
import com.aivora.app.data.model.UserDto
import com.aivora.app.ui.theme.AivoraColors
import com.aivora.app.data.api.ApiErrors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Shared people list for New chat / New group / Add participants. */
@Composable
fun rememberPeopleSearch(query: String, excludeIds: Set<String> = emptySet()): PeopleSearchState {
    val seed = remember(query) {
        val q = query.trim()
        InMemoryPeopleStore.cached(q)
            ?: if (q.isEmpty()) InMemoryPeopleStore.directory.value else emptyList()
    }
    var people by remember(query) {
        mutableStateOf(seed.filter { it.id !in excludeIds })
    }
    var error by remember(query) { mutableStateOf<String?>(null) }
    var loading by remember(query) { mutableStateOf(seed.isEmpty()) }
    val api = remember { ChatRepository.api() }
    LaunchedEffect(query, excludeIds) {
        val q = query.trim()
        val cached = InMemoryPeopleStore.cached(q)
            ?: if (q.isEmpty()) InMemoryPeopleStore.directory.value.takeIf { it.isNotEmpty() } else null
        if (cached != null) {
            people = cached.filter { it.id !in excludeIds }
            loading = false
        }
        // Debounce typing; blank directory can fetch immediately when cold.
        if (q.isNotEmpty()) delay(220)
        // A new keystroke cancels this effect; that cancellation is not an error to show.
        try {
            val list = api.getPeopleSearch(q.ifBlank { null }, limit = 100).items
            InMemoryPeopleStore.put(q, list)
            people = list.filter { it.id !in excludeIds }
            error = null
            loading = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (people.isEmpty()) error = ApiErrors.message(e, "Could not load people")
            loading = false
        }
    }
    return PeopleSearchState(people, error, loading)
}

data class PeopleSearchState(
    val people: List<UserDto>,
    val error: String?,
    val loading: Boolean = false,
)

fun UserDto.displayLabel(): String =
    displayName?.takeIf { it.isNotBlank() }
        ?: phoneDisplay
        ?: phone
        ?: "User"

@Composable
fun PeopleSelectList(
    people: List<UserDto>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.5f), RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        AivoraNoOverscroll {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                people.filter { !it.id.isNullOrBlank() }.forEach { user ->
                    key(user.id) {
                        val id = user.id!!
                        val name = user.displayLabel()
                        val about = user.about ?: user.phone.orEmpty()
                        val isOn = id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(id) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(name, size = 40, imageUrl = user.avatarUrl)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(about, fontSize = 13.sp, color = AivoraColors.TextSecondary)
                            }
                            SelectCircle(selected = isOn)
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 66.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(0.35f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PeopleTapList(
    people: List<UserDto>,
    onPersonClick: (UserDto) -> Unit,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    AivoraNoOverscroll {
        Column(modifier = modifier.verticalScroll(rememberScrollState())) {
            header?.invoke()
            people.filter { !it.id.isNullOrBlank() }.forEach { user ->
                key(user.id) {
                    PersonRow(
                        name = user.displayLabel(),
                        subtitle = user.phoneDisplay ?: user.phone ?: "",
                        onClick = { onPersonClick(user) },
                        avatarUrl = user.avatarUrl,
                    )
                }
            }
            footer?.invoke()
        }
    }
}

@Composable
private fun SelectCircle(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(AivoraColors.Primary)
                } else {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                AppIcons.Check,
                contentDescription = null,
                tint = AivoraColors.OnPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
