package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppNotificationEntity
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.ui.components.NotificationsSheet
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MundoScreen(
    posts: List<SocialFeedPostEntity>,
    sellerProfile: SellerProfileEntity?,
    notifications: List<AppNotificationEntity> = emptyList(),
    unreadNotificationsCount: Int = 0,
    onMarkNotificationRead: (String) -> Unit = {},
    onMarkAllNotificationsRead: () -> Unit = {},
    onNotificationClick: (AppNotificationEntity) -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onToggleLike: (SocialFeedPostEntity) -> Unit,
    onObserveComments: (String) -> Flow<List<SocialFeedCommentEntity>>,
    onAddComment: (SocialFeedPostEntity, String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onStartTextChat: (SocialFeedPostEntity) -> Unit,
    onGoToPublishMundo: () -> Unit,
    searchQuery: String = "",
    savedTargetIds: Set<String> = emptySet(),
    onToggleSavePost: (SocialFeedPostEntity) -> Unit = {},
    onConnectAuthor: (SocialFeedPostEntity) -> Unit = {},
    onReportPost: (SocialFeedPostEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeCommentPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    val filteredPosts = remember(posts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) posts
        else posts.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.authorName.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                onRefresh()
                isRefreshing = false
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (filteredPosts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.widthIn(max = 380.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Nenhuma reflexão publicada ainda",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Button(onClick = onGoToPublishMundo) {
                            Text("Partilhar Reflexão")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredPosts, key = { it.id }) { post ->
                        SocialFeedPostCard(
                            post = post,
                            isSaved = post.id in savedTargetIds,
                            onToggleLike = { onToggleLike(post) },
                            onOpenComments = { activeCommentPost = post },
                            onStartTextChat = { onStartTextChat(post) },
                            onToggleSave = { onToggleSavePost(post) },
                            onConnectAuthor = { onConnectAuthor(post) },
                            onReportPost = { onReportPost(post) },
                        )
                    }
                }
            }
        }
    }

    activeCommentPost?.let { selected ->
        val currentPost = posts.firstOrNull { it.id == selected.id } ?: selected
        val comments by onObserveComments(currentPost.id).collectAsStateWithLifecycle(initialValue = emptyList())
        SocialPostCommentsSheet(
            post = currentPost,
            comments = comments,
            sellerProfile = sellerProfile,
            onDismiss = { activeCommentPost = null },
            onSendComment = { authorName, text ->
                onAddComment(
                    currentPost,
                    authorName,
                    sellerProfile?.let { "${it.originMunicipality}, ${it.originProvince}" } ?: "Angola",
                    text,
                ) { res ->
                    res.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Erro ao comentar.", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = onMarkNotificationRead,
            onMarkAllRead = onMarkAllNotificationsRead,
            onNotificationClick = { notif ->
                showNotificationsSheet = false
                onNotificationClick(notif)
            },
            onDismiss = { showNotificationsSheet = false },
        )
    }
}
