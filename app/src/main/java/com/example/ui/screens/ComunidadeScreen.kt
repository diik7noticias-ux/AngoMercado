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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.AngolaGeography
import com.example.data.ConnectionStatus
import com.example.data.EmotionalCategory
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Close
import com.example.ui.GuestCommenterMemory
import com.example.ui.SocialRankingHelper
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.CommentBubbleCard
import com.example.ui.components.GuestCommentIdentitySelector
import com.example.ui.components.KonexaoFeedSkeletonList
import com.example.ui.components.UnifiedSocialCard
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import com.example.util.DeviceLocationResolver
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
    onAddComment: (SocialFeedPostEntity, String, String, String, String?, (Result<Unit>) -> Unit) -> Unit,
    onStartTextChat: (SocialFeedPostEntity) -> Unit,
    onGoToPublishComunidade: () -> Unit,
    searchQuery: String = "",
    selectedProvince: String = "Luanda",
    selectedMunicipality: String = "Todos",
    onSelectMunicipality: (String) -> Unit = {},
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
    var selectedCategory by remember { mutableStateOf(EmotionalCategory.ALL) }
    var onlyConnected by remember { mutableStateOf(false) }
    val activeProvince = remember(selectedProvince, sellerProfile) {
        selectedProvince.takeIf { it.isNotBlank() && it != "Todas" }
            ?: sellerProfile?.originProvince?.takeIf { it.isNotBlank() }
            ?: "Luanda"
    }
    val activeMunicipality = remember(selectedMunicipality) {
        selectedMunicipality.takeIf { it.isNotBlank() && it != "Todos" } ?: "Todos"
    }
    var geoScope by remember { mutableStateOf("PROVINCIA") } // PROVINCIA | TODOS
    LaunchedEffect(activeProvince, activeMunicipality) {
        geoScope = "PROVINCIA"
    }
    var activeCommentPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var activeAuthorPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }

    val filteredPosts = remember(posts, selectedCategory, searchQuery, activeProvince, activeMunicipality, geoScope, onlyConnected, connectedPeerNames) {
        val now = System.currentTimeMillis()
        val nonExpired = posts.filter { !it.isExpired(now) }
        val byGeo = when {
            geoScope == "TODOS" -> nonExpired
            activeMunicipality != "Todos" -> nonExpired.filter { post ->
                AngolaGeography.matchesMunicipality(post.authorLocation, activeMunicipality, activeProvince)
            }
            else -> nonExpired.filter { post ->
                AngolaGeography.matchesProvince(post.authorLocation, activeProvince)
            }
        }
        val byConnected = if (onlyConnected) {
            byGeo.filter { it.authorName.trim().lowercase() in connectedPeerNames }
        } else {
            byGeo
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
            viewerMunicipality = if (activeMunicipality != "Todos") activeMunicipality else (sellerProfile?.originMunicipality ?: ""),
            viewerProvince = activeProvince,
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
                            text = when {
                                geoScope != "TODOS" && activeMunicipality != "Todos" ->
                                    "Sem publicações em $activeMunicipality por agora"
                                geoScope != "TODOS" ->
                                    "Sem publicações em $activeProvince por agora"
                                else ->
                                    "Ainda sem publicações nesta categoria"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        if (geoScope != "TODOS" && activeMunicipality != "Todos") {
                            FilterChip(
                                selected = false,
                                onClick = { onSelectMunicipality("Todos") },
                                label = { Text("Ver toda a província ($activeProvince)") },
                            )
                        } else if (geoScope != "TODOS") {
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
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredPosts, key = { it.id }) { post ->
                        val isOwner = !post.isSeed && sellerProfile != null && (
                            (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
                            )
                        val isSelfAuthor = !post.isSeed && sellerProfile != null && (
                            (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
                            )
                        val isAuthorOnline = isAuthorPresentOnline(
                            onlineAuthorKeys = onlineAuthorKeys,
                            authorDeviceId = post.authorId,
                            authorName = post.authorName,
                            isSeed = post.isSeed,
                            isSelf = isSelfAuthor,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SocialPostCommentsSheet(
    post: SocialFeedPostEntity,
    comments: List<SocialFeedCommentEntity>,
    sellerProfile: SellerProfileEntity?,
    guestCommenter: GuestCommenterMemory = GuestCommenterMemory(),
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    onDismiss: () -> Unit,
    onSendComment: (
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var resolvedLocalProvince by remember(deviceProvince) { mutableStateOf(deviceProvince) }
    LaunchedEffect(Unit) {
        if (DeviceLocationResolver.hasLocationPermission(context)) {
            val resolved = DeviceLocationResolver.resolveAngolaProvince(context)
            if (!resolved.isNullOrBlank()) {
                resolvedLocalProvince = resolved
                onDeviceProvinceResolved(resolved)
            }
        } else if (deviceProvince.isNullOrBlank()) {
            onRequestDeviceProvincePermission()
        }
    }

    val effectiveCommentProvince = remember(
        resolvedLocalProvince,
        deviceProvince,
        sellerProfile?.originProvince,
        guestCommenter.province,
    ) {
        resolvedLocalProvince?.takeIf { it.isNotBlank() }
            ?: deviceProvince?.takeIf { it.isNotBlank() }
            ?: sellerProfile?.originProvince?.takeIf { it.isNotBlank() }
            ?: guestCommenter.province.takeIf { it.isNotBlank() }
            ?: "Luanda"
    }

    var commentAsAnonymous by remember { mutableStateOf(false) }
    var guestName by remember(guestCommenter.name) {
        mutableStateOf(
            guestCommenter.name.takeUnless { it.equals("Anónimo", ignoreCase = true) || it.equals("Anonimo", ignoreCase = true) }.orEmpty(),
        )
    }
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<SocialFeedCommentEntity?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val topLevelComments = remember(comments) {
        comments.filter { it.parentCommentId == null }
    }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId != null }.groupBy { it.parentCommentId!! }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Fechar comentários")
                }
            }
            HorizontalDivider()

            if (topLevelComments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Seja o primeiro a comentar nesta publicação.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(topLevelComments, key = { it.id }) { parent ->
                        val childReplies = repliesByParent[parent.id].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CommentBubbleCard(
                                commentId = parent.id,
                                authorName = parent.authorName,
                                authorLocation = parent.authorLocation,
                                text = parent.text,
                                createdAt = parent.createdAt,
                                roleBadge = if (parent.isSeedReply) "Agente" else null,
                                isHighlightedAuthor = parent.isSeedReply,
                                replyToLabel = null,
                                onReplyClick = {
                                    replyingTo = parent
                                    validationError = null
                                },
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
                                            .height(64.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    )
                                    CommentBubbleCard(
                                        commentId = reply.id,
                                        authorName = reply.authorName,
                                        authorLocation = reply.authorLocation,
                                        text = reply.text,
                                        createdAt = reply.createdAt,
                                        roleBadge = if (reply.isSeedReply) "Agente" else null,
                                        isHighlightedAuthor = reply.isSeedReply,
                                        replyToLabel = "Resposta a ${parent.authorName}",
                                        onReplyClick = {
                                            replyingTo = reply
                                            validationError = null
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            if (sellerProfile == null) {
                GuestCommentIdentitySelector(
                    commentAsAnonymous = commentAsAnonymous,
                    guestName = guestName,
                    onSelectAnonymous = { anon ->
                        commentAsAnonymous = anon
                        validationError = null
                    },
                    onGuestNameChange = {
                        guestName = it
                        validationError = null
                    },
                )
            }

            replyingTo?.let { target ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "A responder a ${target.authorName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cancelar resposta",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { replyingTo = null },
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("social_comment_validation_error"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = {
                        commentText = it
                        validationError = null
                    },
                    placeholder = {
                        Text(
                            if (replyingTo != null) "Escrever resposta..."
                            else "Escrever comentário...",
                        )
                    },
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_comment_input"),
                )
                IconButton(
                    enabled = !isSubmitting,
                    onClick = {
                        val trimmed = commentText.trim()
                        if (trimmed.isEmpty() || isSubmitting) return@IconButton
                        val name = if (sellerProfile != null) {
                            sellerProfile.name.ifBlank { "Anónimo" }
                        } else if (commentAsAnonymous) {
                            "Anónimo"
                        } else {
                            val cleanGuest = guestName.trim()
                            if (cleanGuest.isEmpty()) {
                                validationError = "Digite o seu nome ou escolha comentar como anónimo."
                                return@IconButton
                            }
                            cleanGuest
                        }
                        val targetParentId = replyingTo?.let { it.parentCommentId ?: it.id }
                        isSubmitting = true
                        onSendComment(name, effectiveCommentProvince, trimmed, targetParentId) { res ->
                            isSubmitting = false
                            res.onSuccess {
                                commentText = ""
                                replyingTo = null
                                validationError = null
                            }.onFailure { err ->
                                validationError = err.message ?: "Erro ao comentar."
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .testTag("social_comment_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Enviar comentário",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
