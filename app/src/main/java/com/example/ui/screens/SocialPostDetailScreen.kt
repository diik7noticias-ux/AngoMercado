package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatIdentityHelper
import com.example.data.ConnectionStatus
import com.example.data.FeedType
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.ui.GuestCommenterMemory
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.CommentBubbleCard
import com.example.ui.components.UnifiedSocialCard
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialPostDetailScreen(
    postId: String,
    post: SocialFeedPostEntity?,
    isLoading: Boolean = false,
    repository: ProductRepository,
    sellerProfile: SellerProfileEntity?,
    guestCommenter: GuestCommenterMemory = GuestCommenterMemory(),
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    openCommentsInitially: Boolean = false,
    onBack: () -> Unit,
    onSyncComments: (String) -> Unit = {},
    onRecordView: (String) -> Unit = {},
    onToggleLike: (SocialFeedPostEntity) -> Unit = {},
    onToggleDislike: (SocialFeedPostEntity) -> Unit = {},
    onReactEmoji: (SocialFeedPostEntity, String) -> Unit = { _, _ -> },
    onObserveComments: (String) -> Flow<List<SocialFeedCommentEntity>> = { emptyFlow() },
    onAddComment: (
        SocialFeedPostEntity,
        String,
        String,
        String,
        String?,
        (Result<Unit>) -> Unit,
    ) -> Unit = { _, _, _, _, _, cb -> cb(Result.success(Unit)) },
    onOpenTextChat: (SocialFeedPostEntity) -> Unit = {},
    savedTargetIds: Set<String> = emptySet(),
    connectedPeerNames: Set<String> = emptySet(),
    connectionStatusByPeer: Map<String, String> = emptyMap(),
    onlineAuthorKeys: Set<String> = emptySet(),
    isOnline: Boolean = true,
    onConnectAuthor: (SocialFeedPostEntity, (Boolean) -> Unit) -> Unit = { _, onDone -> onDone(false) },
    onAcceptConnection: (String) -> Unit = {},
    onCancelConnectionRequest: (String) -> Unit = {},
    onDisconnectAuthor: (String) -> Unit = {},
    onUnfollowAgent: (SocialFeedPostEntity) -> Unit = {},
    onToggleSavePost: (SocialFeedPostEntity) -> Unit = {},
    onEditPost: (SocialFeedPostEntity) -> Unit = {},
    onDeletePost: (SocialFeedPostEntity) -> Unit = {},
    onSponsorPost: (SocialFeedPostEntity) -> Unit = {},
    onReportPost: (SocialFeedPostEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showCommentsSheet by remember(postId, openCommentsInitially) {
        mutableStateOf(openCommentsInitially)
    }
    var showAuthorSheet by remember { mutableStateOf(false) }

    LaunchedEffect(postId) {
        if (postId.isNotBlank()) {
            onSyncComments(postId)
            onRecordView(postId)
        }
    }

    val comments by onObserveComments(post?.id ?: postId).collectAsStateWithLifecycle(initialValue = emptyList())

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = post?.title?.ifBlank {
                            "Konexão"
                        } ?: tr("Publicação"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("social_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        when {
            post == null && isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = tr("A carregar publicação..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            post == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = tr("Publicação não encontrada ou já expirou."),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("social_detail_missing_back"),
                        ) {
                            Text(tr("Voltar"))
                        }
                    }
                }
            }

            else -> {
                val isOwner = !post.isSeed && sellerProfile != null && (
                    (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                        (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
                    )
                val topLevelComments = remember(comments) {
                    comments.filter { it.parentCommentId == null }
                }
                val repliesByParent = remember(comments) {
                    comments.filter { it.parentCommentId != null }.groupBy { it.parentCommentId!! }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "card_${post.id}") {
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
                                onAuthorClick = { showAuthorSheet = true },
                                onToggleLike = { onToggleLike(post) },
                                onToggleDislike = { onToggleDislike(post) },
                                onSelectReaction = { emoji -> onReactEmoji(post, emoji) },
                                onOpenComments = { showCommentsSheet = true },
                                onToggleSave = { onToggleSavePost(post) },
                                onEditPost = { onEditPost(post) },
                                onDeletePost = { onDeletePost(post) },
                                onSponsorPost = { onSponsorPost(post) },
                                onReportPost = { onReportPost(post) },
                            )
                        }

                        item(key = "actions_${post.id}") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { showCommentsSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("social_detail_comment_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(trFormat("Comentar (%d)", comments.size))
                                }
                                if (!isOwner && !post.isSeed) {
                                    val peerKey = post.authorName.trim().lowercase()
                                    val isConnected = peerKey in connectedPeerNames
                                    val connStatus = connectionStatusByPeer[peerKey]
                                        ?: if (isConnected) ConnectionStatus.ACCEPTED else null
                                    val isCommercialAuthor = ChatIdentityHelper.isCommercialAccount(
                                        post.accountType,
                                        post.authorBadge,
                                    )
                                    val canChatNow = isCommercialAuthor || connStatus == ConnectionStatus.ACCEPTED
                                    OutlinedButton(
                                        onClick = {
                                            when {
                                                canChatNow -> onOpenTextChat(post)
                                                connStatus == ConnectionStatus.PENDING_INCOMING -> onAcceptConnection(post.authorName)
                                                connStatus == ConnectionStatus.PENDING_OUTGOING -> Unit
                                                else -> onConnectAuthor(post) {}
                                            }
                                        },
                                        enabled = canChatNow || connStatus != ConnectionStatus.PENDING_OUTGOING,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("social_detail_chat_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Sms,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tr(
                                                when {
                                                    canChatNow -> "Conversar"
                                                    connStatus == ConnectionStatus.PENDING_OUTGOING -> "Pedido enviado"
                                                    connStatus == ConnectionStatus.PENDING_INCOMING -> "Aceitar conexão"
                                                    else -> "Conectar p/ conversar"
                                                },
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "comments_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider()
                                Text(
                                    text = trFormat("Comentários (%d)", comments.size),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        if (topLevelComments.isEmpty()) {
                            item(key = "no_comments") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = tr("Seja o primeiro a comentar nesta publicação."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        } else {
                            items(topLevelComments, key = { it.id }) { parent ->
                                val childReplies = repliesByParent[parent.id].orEmpty()
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CommentBubbleCard(
                                        commentId = parent.id,
                                        authorName = parent.authorName,
                                        authorLocation = parent.authorLocation,
                                        text = parent.text,
                                        createdAt = parent.createdAt,
                                        roleBadge = if (parent.isSeedReply) tr("Agente") else null,
                                        isHighlightedAuthor = parent.isSeedReply,
                                        replyToLabel = null,
                                        onReplyClick = { showCommentsSheet = true },
                                    )
                                    childReplies.forEach { reply ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(56.dp)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                            )
                                            CommentBubbleCard(
                                                commentId = reply.id,
                                                authorName = reply.authorName,
                                                authorLocation = reply.authorLocation,
                                                text = reply.text,
                                                createdAt = reply.createdAt,
                                                roleBadge = if (reply.isSeedReply) tr("Agente") else null,
                                                isHighlightedAuthor = reply.isSeedReply,
                                                replyToLabel = trFormat("Resposta a %s", parent.authorName),
                                                onReplyClick = { showCommentsSheet = true },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showCommentsSheet) {
                    SocialPostCommentsSheet(
                        post = post,
                        comments = comments,
                        sellerProfile = sellerProfile,
                        guestCommenter = guestCommenter,
                        deviceProvince = deviceProvince,
                        onDeviceProvinceResolved = onDeviceProvinceResolved,
                        onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
                        onDismiss = { showCommentsSheet = false },
                        onSendComment = { authorName, authorLocation, text, parentCommentId, onResult ->
                            onAddComment(post, authorName, authorLocation, text, parentCommentId, onResult)
                        },
                    )
                }

                if (showAuthorSheet) {
                    val peerKey = post.authorName.trim().lowercase()
                    val isConnected = peerKey in connectedPeerNames
                    val connStatus = connectionStatusByPeer[peerKey]
                        ?: if (isConnected) ConnectionStatus.ACCEPTED else null
                    val isVerifiedBadge = post.authorBadge.contains("Verificad", ignoreCase = true)
                    val initialTier = inferAuthorAccountTier(
                        badge = post.authorBadge.ifBlank { if (post.isStoreAuthor()) "Loja Oficial" else "Membro" },
                        isVerified = isVerifiedBadge,
                        isSeed = post.isSeed,
                        remoteProfile = if (isOwner) sellerProfile else null,
                    )
                    AuthorProfileBottomSheet(
                        author = AuthorProfileSheetData(
                            name = post.authorName,
                            location = post.authorLocation,
                            badge = if (post.isSeed && post.authorBadge.isNotBlank()) post.authorBadge else if (post.isStoreAuthor()) "Loja Oficial" else "Membro",
                            avatarPath = post.authorAvatar,
                            accountTier = initialTier,
                            isVerified = isVerifiedBadge,
                            companyNif = if (isOwner) sellerProfile?.companyNif.orEmpty() else "",
                            bio = if (isOwner) sellerProfile?.bio.orEmpty() else "",
                            maritalStatus = if (isOwner) sellerProfile?.maritalStatus.orEmpty() else "",
                            sourceArea = "Konexão",
                            lookupDeviceId = post.authorId,
                            lookupContact = if (isOwner) sellerProfile?.contact.orEmpty() else "",
                            postsCount = 1,
                            totalViews = post.viewsCount,
                            totalReactions = post.likesCount + post.dislikesCount,
                            connectionsCount = if (isOwner) {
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
                                authorContact = if (isOwner) sellerProfile?.contact.orEmpty() else "",
                                isSeed = post.isSeed,
                                isSelf = isOwner,
                                isLocalDeviceOnline = isOnline,
                            ),
                            isSeed = post.isSeed,
                            isSelf = isOwner,
                            onConnect = { onDone -> onConnectAuthor(post, onDone) },
                            onAcceptIncoming = { onAcceptConnection(post.authorName) },
                            onCancelRequest = { onCancelConnectionRequest(post.authorName) },
                            onDisconnect = { onDisconnectAuthor(post.authorName) },
                            onUnfollowAgent = { onUnfollowAgent(post) },
                            onStartChat = { onOpenTextChat(post) },
                        ),
                        repository = repository,
                        onDismiss = { showAuthorSheet = false },
                    )
                }
            }
        }
    }
}
