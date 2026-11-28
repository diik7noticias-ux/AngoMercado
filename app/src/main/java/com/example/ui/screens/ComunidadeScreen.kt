package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.EmotionalCategory
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.ui.SocialRankingHelper
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.KonexaoFeedSkeletonList
import com.example.ui.components.UnifiedSocialCard
import com.example.ui.components.inferAuthorAccountTier
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComunidadeScreen(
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
    onAddComment: (SocialFeedPostEntity, String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onStartTextChat: (SocialFeedPostEntity) -> Unit,
    onGoToPublishComunidade: () -> Unit,
    searchQuery: String = "",
    selectedProvince: String = "Todas",
    selectedMunicipality: String = "Todos",
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    savedTargetIds: Set<String> = emptySet(),
    connectedPeerNames: Set<String> = emptySet(),
    onToggleSavePost: (SocialFeedPostEntity) -> Unit = {},
    onConnectAuthor: (SocialFeedPostEntity, (Boolean) -> Unit) -> Unit = { _, onDone -> onDone(false) },
    onUnfollowAgent: (SocialFeedPostEntity) -> Unit = {},
    onReportPost: (SocialFeedPostEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedCategory by remember { mutableStateOf(EmotionalCategory.ALL) }
    var onlyConnected by remember { mutableStateOf(false) }
    val activeMunicipality = remember(selectedMunicipality, sellerProfile) {
        when {
            selectedMunicipality != "Todos" && selectedMunicipality.isNotBlank() -> selectedMunicipality
            sellerProfile?.originMunicipality?.isNotBlank() == true -> sellerProfile.originMunicipality
            else -> "Luanda"
        }
    }
    var geoScope by remember { mutableStateOf("MUNICIPIO") } // MUNICIPIO | PROVINCIA | TODOS
    var activeCommentPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var activeAuthorPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }

    val filteredPosts = remember(posts, selectedCategory, searchQuery, selectedProvince, activeMunicipality, onlyConnected, connectedPeerNames) {
        val byConnected = if (onlyConnected) {
            posts.filter { it.authorName.trim().lowercase() in connectedPeerNames }
        } else {
            posts
        }
        val byCat = if (selectedCategory == EmotionalCategory.ALL) {
            byConnected
        } else {
            byConnected.filter { it.emotionalCategory.equals(selectedCategory, ignoreCase = true) }
        }
        val q = searchQuery.trim().lowercase()
        val matching = if (q.isEmpty()) byCat else byCat.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.authorName.lowercase().contains(q) ||
                it.authorLocation.lowercase().contains(q)
        }
        SocialRankingHelper.rankCommunityPosts(
            posts = matching,
            viewerMunicipality = activeMunicipality,
            viewerProvince = selectedProvince,
            connectedNames = connectedPeerNames,
        )
    }

    val categoryOptions = listOf(
        EmotionalCategory.ALL to "Todas",
        EmotionalCategory.HUMOR to "😂 Humor",
        EmotionalCategory.DEBATE to "💬 Debate",
        EmotionalCategory.ALERTA to "📢 Alerta",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (connectedPeerNames.isNotEmpty() || onlyConnected) {
                item {
                    FilterChip(
                        selected = onlyConnected,
                        onClick = { onlyConnected = !onlyConnected },
                        label = { Text("🤝 Só Conectados") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("comunidade_filter_connected"),
                    )
                }
            }
            items(categoryOptions) { (key, label) ->
                val selected = selectedCategory == key
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("comunidade_filter_$key"),
                )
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
                    testTag = "comunidade_shimmer_skeleton",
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
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = if (geoScope == "MUNICIPIO") {
                                "Sem publicações em $activeMunicipality por agora"
                            } else {
                                "Ainda sem publicações nesta categoria"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        if (geoScope == "MUNICIPIO") {
                            FilterChip(
                                selected = false,
                                onClick = { geoScope = "TODOS" },
                                label = { Text("Ver de Toda Angola") },
                            )
                        }
                        Button(onClick = onGoToPublishComunidade) {
                            Text("Iniciar Debate ou Humor")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredPosts, key = { it.id }) { post ->
                        UnifiedSocialCard(
                            post = post,
                            repository = repository,
                            isSaved = post.id in savedTargetIds,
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

    activeAuthorPost?.let { post ->
        val authorPosts = remember(posts, post.authorName) {
            posts.filter { it.authorName.equals(post.authorName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) {
            authorPosts.sumOf { it.likesCount + it.dislikesCount }
        }
        val isConnected = post.authorName.trim().lowercase() in connectedPeerNames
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
                sourceArea = "Comunidade",
                lookupDeviceId = post.authorId,
                postsCount = authorPosts.size.coerceAtLeast(1),
                totalViews = totalViews,
                totalReactions = totalReactions,
                connectionsCount = if (isSelf) {
                    maxOf(post.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    post.authorConnectionsCount
                },
                isConnected = isConnected,
                isSeed = post.isSeed,
                isSelf = isSelf,
                onConnect = { onDone -> onConnectAuthor(post, onDone) },
                onUnfollowAgent = { onUnfollowAgent(post) },
                onStartChat = { onStartTextChat(post) },
            ),
            repository = repository,
            onDismiss = { activeAuthorPost = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SocialPostCommentsSheet(
    post: SocialFeedPostEntity,
    comments: List<SocialFeedCommentEntity>,
    sellerProfile: SellerProfileEntity?,
    onDismiss: () -> Unit,
    onSendComment: (authorName: String, text: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    var guestName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Comentários (${comments.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = post.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider()

            if (comments.isEmpty()) {
                Text(
                    text = "Seja o primeiro a comentar nesta publicação.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = comment.authorLocation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }

            if (sellerProfile == null) {
                OutlinedTextField(
                    value = guestName,
                    onValueChange = { guestName = it },
                    label = { Text("O seu nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Escrever comentário em texto...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_comment_input"),
                )
                IconButton(
                    onClick = {
                        val trimmed = commentText.trim()
                        if (trimmed.isNotBlank()) {
                            val name = sellerProfile?.name?.ifBlank { guestName } ?: guestName
                            onSendComment(name, trimmed)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("social_comment_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Enviar comentário",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
