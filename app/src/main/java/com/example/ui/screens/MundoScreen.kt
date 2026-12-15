package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ConnectionStatus
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.ui.GuestCommenterMemory
import com.example.ui.SocialRankingHelper
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.KonexaoFeedSkeletonList
import com.example.ui.components.UnifiedSocialCard
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MundoScreen(
    posts: List<SocialFeedPostEntity>,
    repository: ProductRepository,
    sellerProfile: SellerProfileEntity?,
    isSearchBarOpen: Boolean = false,
    onCollapseSearchKeepText: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onRecordPostView: (String) -> Unit = {},
    onToggleLike: (SocialFeedPostEntity) -> Unit,
    onToggleDislike: (SocialFeedPostEntity) -> Unit = {},
    onObserveComments: (String) -> Flow<List<SocialFeedCommentEntity>>,
    onAddComment: (SocialFeedPostEntity, String, String, String, String?, (Result<Unit>) -> Unit) -> Unit,
    onStartTextChat: (SocialFeedPostEntity) -> Unit,
    onGoToPublishMundo: () -> Unit,
    searchQuery: String = "",
    selectedProvince: String = "Todas",
    guestCommenter: GuestCommenterMemory = GuestCommenterMemory(),
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    savedTargetIds: Set<String> = emptySet(),
    connectedPeerNames: Set<String> = emptySet(),
    connectionStatusByPeer: Map<String, String> = emptyMap(),
    onlineAuthorKeys: Set<String> = emptySet(),
    isOnline: Boolean = true,
    onToggleSavePost: (SocialFeedPostEntity) -> Unit = {},
    onConnectAuthor: (SocialFeedPostEntity, (Boolean) -> Unit) -> Unit = { _, onDone -> onDone(false) },
    onAcceptConnection: (String) -> Unit = {},
    onCancelConnectionRequest: (String) -> Unit = {},
    onDisconnectAuthor: (String) -> Unit = {},
    onUnfollowAgent: (SocialFeedPostEntity) -> Unit = {},
    onEditPost: (SocialFeedPostEntity) -> Unit = {},
    onDeletePost: (SocialFeedPostEntity) -> Unit = {},
    onSponsorPost: (SocialFeedPostEntity) -> Unit = {},
    onReportPost: (SocialFeedPostEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var onlyConnected by remember { mutableStateOf(false) }
    var activeCommentPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var activeAuthorPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }

    val filteredPosts = remember(posts, searchQuery, onlyConnected, connectedPeerNames) {
        val now = System.currentTimeMillis()
        val nonExpired = posts.filter { !it.isExpired(now) }
        val base = if (onlyConnected) {
            nonExpired.filter { it.authorName.trim().lowercase() in connectedPeerNames }
        } else {
            nonExpired
        }
        val q = searchQuery.trim().lowercase()
        val matched = if (q.isEmpty()) base else base.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.authorName.lowercase().contains(q) ||
                it.authorLocation.lowercase().contains(q)
        }
        SocialRankingHelper.rankMundoPosts(matched, connectedNames = connectedPeerNames)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (connectedPeerNames.isNotEmpty() || onlyConnected) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = !onlyConnected,
                        onClick = { onlyConnected = false },
                        label = { Text("🌍 Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("mundo_filter_all"),
                    )
                }
                item {
                    FilterChip(
                        selected = onlyConnected,
                        onClick = { onlyConnected = !onlyConnected },
                        label = { Text("🤝 Só Conectados") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("mundo_filter_connected"),
                    )
                }
            }
        }
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(isSearchBarOpen) {
                    if (isSearchBarOpen) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            keyboardController?.hide()
                            onCollapseSearchKeepText()
                        }
                    }
                },
        ) {
            if ((isLoading || isRefreshing) && posts.isEmpty()) {
                KonexaoFeedSkeletonList(
                    showMediaPlaceholder = false,
                    testTag = "mundo_shimmer_skeleton",
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (filteredPosts.isEmpty()) {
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
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredPosts, key = { it.id }) { post ->
                        val isOwner = !post.isSeed && sellerProfile != null && (
                            (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
                            )
                        val isAuthorOnline = isAuthorPresentOnline(
                            onlineAuthorKeys = onlineAuthorKeys,
                            authorDeviceId = post.authorId,
                            authorName = post.authorName,
                            isSeed = post.isSeed,
                            isSelf = isOwner,
                            isLocalDeviceOnline = isOnline,
                        )
                        UnifiedSocialCard(
                            post = post,
                            repository = repository,
                            isSaved = post.id in savedTargetIds,
                            isOwner = isOwner,
                            isAuthorOnline = isAuthorOnline,
                            currentInviteCode = sellerProfile?.accountNumber.orEmpty(),
                            onAuthorClick = {
                                onRecordPostView(post.id)
                                activeAuthorPost = post
                            },
                            onToggleLike = { onToggleLike(post) },
                            onToggleDislike = { onToggleDislike(post) },
                            onOpenComments = {
                                onRecordPostView(post.id)
                                activeCommentPost = post
                            },
                            onToggleSave = { onToggleSavePost(post) },
                            onEditPost = { onEditPost(post) },
                            onDeletePost = { onDeletePost(post) },
                            onSponsorPost = { onSponsorPost(post) },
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
            guestCommenter = guestCommenter,
            deviceProvince = deviceProvince,
            onDeviceProvinceResolved = onDeviceProvinceResolved,
            onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
            onDismiss = { activeCommentPost = null },
            onSendComment = { authorName, authorLocation, text, parentCommentId, onResult ->
                onAddComment(
                    currentPost,
                    authorName,
                    authorLocation,
                    text,
                    parentCommentId,
                    onResult,
                )
            },
        )
    }

    activeAuthorPost?.let { post ->
        val authorPosts = remember(posts, post.authorName) {
            posts.filter { it.authorName.equals(post.authorName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) {
            authorPosts.sumOf { it.likesCount + it.dislikesCount }
        }
        val peerKey = post.authorName.trim().lowercase()
        val isConnected = peerKey in connectedPeerNames
        val connStatus = connectionStatusByPeer[peerKey]
            ?: if (isConnected) ConnectionStatus.ACCEPTED else null
        val isSelf = !post.isSeed && sellerProfile != null && (
            (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
            )
        val isVerifiedBadge = post.authorBadge.contains("Verificad", ignoreCase = true)
        val initialTier = inferAuthorAccountTier(
            badge = post.authorBadge,
            isVerified = isVerifiedBadge,
            isSeed = post.isSeed,
            remoteProfile = if (isSelf) sellerProfile else null,
        )
        AuthorProfileBottomSheet(
            author = AuthorProfileSheetData(
                name = post.authorName,
                location = post.authorLocation,
                badge = post.authorBadge.ifBlank { "Básico" },
                avatarPath = post.authorAvatar,
                accountTier = initialTier,
                isVerified = isVerifiedBadge,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                maritalStatus = if (isSelf) sellerProfile?.maritalStatus.orEmpty() else "",
                sourceArea = "Konexão",
                lookupDeviceId = post.authorId,
                lookupContact = if (isSelf) sellerProfile?.contact.orEmpty() else "",
                postsCount = authorPosts.size.coerceAtLeast(1),
                totalViews = totalViews,
                totalReactions = totalReactions,
                connectionsCount = if (isSelf) {
                    maxOf(post.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    post.authorConnectionsCount
                },
                isConnected = isConnected,
                connectionStatus = connStatus,
                isOnline = isAuthorPresentOnline(
                    onlineAuthorKeys = onlineAuthorKeys,
                    authorDeviceId = post.authorId,
                    authorName = post.authorName,
                    authorContact = if (isSelf) sellerProfile?.contact.orEmpty() else "",
                    isSeed = post.isSeed,
                    isSelf = isSelf,
                    isLocalDeviceOnline = isOnline,
                ),
                isSeed = post.isSeed,
                isSelf = isSelf,
                onConnect = { onDone -> onConnectAuthor(post, onDone) },
                onAcceptIncoming = { onAcceptConnection(post.authorName) },
                onCancelRequest = { onCancelConnectionRequest(post.authorName) },
                onDisconnect = { onDisconnectAuthor(post.authorName) },
                onUnfollowAgent = { onUnfollowAgent(post) },
                onStartChat = { onStartTextChat(post) },
            ),
            repository = repository,
            onDismiss = { activeAuthorPost = null },
        )
    }
}
