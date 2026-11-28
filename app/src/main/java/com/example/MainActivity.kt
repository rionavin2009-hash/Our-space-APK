package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.SessionPreferences
import com.example.data.UsRepository
import com.example.model.CoupleUser
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutFromFirebase
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.CreateContentType
import com.example.ui.screens.CreateMediaSheet
import com.example.ui.screens.DirectMessagesScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StoryViewerOverlay
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.UsPurple
import com.example.ui.theme.UsTheme
import com.example.viewmodel.UiState
import com.example.viewmodel.UsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_REELS = "reels"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_DM = "direct_messages"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UsRootApp()
        }
    }
}

@Composable
fun UsRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessionPrefs = remember(context) { SessionPreferences(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val rememberedUser by sessionPrefs.loggedInUser.collectAsStateWithLifecycle(initialValue = null)
    val darkModeOverride by sessionPrefs.darkModeOverride.collectAsStateWithLifecycle(initialValue = null)
    val isDarkTheme = darkModeOverride ?: isSystemInDarkTheme()

    var currentFirebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGoogleAuthLoading by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }
    var showWelcomeAfterLogin by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentFirebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentFirebaseUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val launchGoogleSignIn = {
        isGoogleAuthLoading = true
        authErrorMessage = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleAuthLoading = false
                currentFirebaseUser = Firebase.auth.currentUser
            },
            onAuthError = { msg ->
                isGoogleAuthLoading = false
                authErrorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isGoogleAuthLoading = false
            }
        )
    }

    UsTheme(darkTheme = isDarkTheme) {
        val fbUser = currentFirebaseUser
        val activeCoupleUser = rememberedUser

        if (activeCoupleUser == null || fbUser == null) {
            LoginScreen(
                pendingCoupleUser = activeCoupleUser,
                isFirebaseSignedIn = fbUser != null,
                isGoogleAuthLoading = isGoogleAuthLoading,
                authErrorMessage = authErrorMessage,
                onCredentialsVerified = { verifiedUser ->
                    showWelcomeAfterLogin = true
                    scope.launch {
                        sessionPrefs.saveLoggedInUser(verifiedUser)
                    }
                    if (Firebase.auth.currentUser == null) {
                        launchGoogleSignIn()
                    }
                },
                onGoogleSignInClick = launchGoogleSignIn,
                onResetPendingUser = {
                    showWelcomeAfterLogin = false
                    authErrorMessage = null
                    scope.launch { sessionPrefs.clearLoggedInUser() }
                }
            )
        } else if (showWelcomeAfterLogin) {
            WelcomeScreen(
                user = activeCoupleUser,
                onContinue = { showWelcomeAfterLogin = false }
            )
        } else {
            val sessionKey = "${fbUser.uid}_${activeCoupleUser.key}"
            key(sessionKey) {
                UsAuthenticatedApp(
                    firebaseUid = fbUser.uid,
                    activeUser = activeCoupleUser,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkMode = { enabled ->
                        scope.launch { sessionPrefs.setDarkMode(enabled) }
                    },
                    onLogout = {
                        showWelcomeAfterLogin = false
                        scope.launch { sessionPrefs.clearLoggedInUser() }
                        signOutFromFirebase(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentFirebaseUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun UsAuthenticatedApp(
    firebaseUid: String,
    activeUser: CoupleUser,
    isDarkTheme: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    val viewModel: UsViewModel = viewModel(
        key = "${firebaseUid}_${activeUser.key}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                UsViewModel(
                    repository = UsRepository(db),
                    firebaseUid = firebaseUid,
                    activeUser = activeUser
                )
            }
        }
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val selectedPostIdForComments by viewModel.selectedPostIdForComments.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val unreadMessageCount = remember(messages, activeUser.key) {
        messages.count { it.senderKey != activeUser.key && activeUser.key !in it.readBy }
    }

    var createSheetType by remember { mutableStateOf<CreateContentType?>(null) }
    var activeStoryAuthor by remember { mutableStateOf<CoupleUser?>(null) }
    var viewedProfileUser by remember(activeUser) { mutableStateOf(activeUser) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val showBottomBar = currentRoute != ROUTE_DM && activeStoryAuthor == null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    val navItemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = UsPurple,
                        selectedTextColor = UsPurple,
                        indicatorColor = UsPurple.copy(alpha = 0.14f)
                    )

                    NavigationBarItem(
                        selected = currentRoute == ROUTE_HOME,
                        onClick = {
                            navController.navigate(ROUTE_HOME) {
                                popUpTo(ROUTE_HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == ROUTE_HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = stringResource(R.string.nav_home)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_home)) },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_home")
                    )

                    NavigationBarItem(
                        selected = currentRoute == ROUTE_SEARCH,
                        onClick = {
                            navController.navigate(ROUTE_SEARCH) {
                                popUpTo(ROUTE_HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == ROUTE_SEARCH) Icons.Filled.Search else Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.nav_search)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_search)) },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_search")
                    )

                    NavigationBarItem(
                        selected = currentRoute == ROUTE_REELS,
                        onClick = {
                            navController.navigate(ROUTE_REELS) {
                                popUpTo(ROUTE_HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == ROUTE_REELS) Icons.Filled.Movie else Icons.Outlined.Movie,
                                contentDescription = stringResource(R.string.nav_reels)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_reels)) },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_reels")
                    )

                    NavigationBarItem(
                        selected = currentRoute == ROUTE_PROFILE,
                        onClick = {
                            viewedProfileUser = activeUser
                            navController.navigate(ROUTE_PROFILE) {
                                popUpTo(ROUTE_HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == ROUTE_PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                                contentDescription = stringResource(R.string.nav_profile)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_profile)) },
                        colors = navItemColors,
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME
            ) {
                composable(ROUTE_HOME) {
                    HomeFeedScreen(
                        activeUser = activeUser,
                        profiles = profiles,
                        postsState = postsState,
                        storiesState = storiesState,
                        unreadMessageCount = unreadMessageCount,
                        onOpenDm = { navController.navigate(ROUTE_DM) },
                        onOpenCreate = { type -> createSheetType = type },
                        onOpenStory = { author -> activeStoryAuthor = author },
                        onToggleLike = { post, force -> viewModel.togglePostLike(post, force) },
                        onOpenComments = { post -> viewModel.openComments(post.id) },
                        onSharePostToDm = { post ->
                            viewModel.sharePostToDm(post) {
                                navController.navigate(ROUTE_DM)
                            }
                        },
                        onOpenProfile = { person ->
                            viewedProfileUser = person
                            navController.navigate(ROUTE_PROFILE)
                        }
                    )
                }

                composable(ROUTE_SEARCH) {
                    SearchScreen(
                        activeUser = activeUser,
                        profiles = profiles,
                        postsState = postsState,
                        onToggleLike = { post, force -> viewModel.togglePostLike(post, force) },
                        onOpenComments = { post -> viewModel.openComments(post.id) },
                        onSharePostToDm = { post ->
                            viewModel.sharePostToDm(post) {
                                navController.navigate(ROUTE_DM)
                            }
                        },
                        onOpenProfile = { person ->
                            viewedProfileUser = person
                            navController.navigate(ROUTE_PROFILE)
                        }
                    )
                }

                composable(ROUTE_REELS) {
                    ReelsScreen(
                        activeUser = activeUser,
                        profiles = profiles,
                        reelsState = reelsState,
                        onToggleLike = { reel, force -> viewModel.toggleReelLike(reel, force) },
                        onCreateReel = { createSheetType = CreateContentType.REEL },
                        onShareReelToDm = { postPreview ->
                            viewModel.sharePostToDm(postPreview) {
                                navController.navigate(ROUTE_DM)
                            }
                        }
                    )
                }

                composable(ROUTE_PROFILE) {
                    ProfileScreen(
                        activeUser = activeUser,
                        viewedUser = viewedProfileUser,
                        profiles = profiles,
                        postsState = postsState,
                        isDarkTheme = isDarkTheme,
                        onSelectViewedUser = { viewedProfileUser = it },
                        onToggleDarkMode = onToggleDarkMode,
                        onUpdateProfile = { bio, avatar -> viewModel.updateProfile(bio, avatar) },
                        onOpenCreatePost = { createSheetType = CreateContentType.POST },
                        onToggleLike = { post, force -> viewModel.togglePostLike(post, force) },
                        onOpenComments = { post -> viewModel.openComments(post.id) },
                        onSharePostToDm = { post ->
                            viewModel.sharePostToDm(post) {
                                navController.navigate(ROUTE_DM)
                            }
                        },
                        onLogout = onLogout
                    )
                }

                composable(ROUTE_DM) {
                    DirectMessagesScreen(
                        activeUser = activeUser,
                        isDarkTheme = isDarkTheme,
                        profiles = profiles,
                        messagesState = messagesState,
                        onSendMessage = { viewModel.sendMessage(it) },
                        onSendHeartBurst = { viewModel.sendHeartBurst() },
                        onMarkRead = { viewModel.markMessagesAsRead(it) },
                        onOpenPartnerProfile = {
                            viewedProfileUser = activeUser.partner
                            navController.navigate(ROUTE_PROFILE)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Full-Screen Story Viewer Overlay
            val storyAuthor = activeStoryAuthor
            if (storyAuthor != null) {
                StoryViewerOverlay(
                    stories = stories,
                    initialAuthor = storyAuthor,
                    activeUser = activeUser,
                    profiles = profiles,
                    onMarkViewed = { viewModel.markStoryViewed(it) },
                    onQuickReplyDm = { reply ->
                        viewModel.sendMessage(reply)
                        navController.navigate(ROUTE_DM)
                    },
                    onClose = { activeStoryAuthor = null }
                )
            }
        }
    }

    // Create Post / Story / Reel Modal Sheet
    val activeCreateType = createSheetType
    if (activeCreateType != null) {
        CreateMediaSheet(
            initialType = activeCreateType,
            onDismiss = { createSheetType = null },
            onCreatePost = { caption, location, base64, preset ->
                viewModel.createPost(caption, location, base64, preset)
            },
            onCreateStory = { caption, base64, preset ->
                viewModel.createStory(caption, base64, preset)
            },
            onCreateReel = { caption, audio, accent, base64, preset ->
                viewModel.createReel(caption, audio, accent, base64, preset)
            }
        )
    }

    // Live Comments Bottom Sheet
    val commentPost = remember(selectedPostIdForComments, posts) {
        selectedPostIdForComments?.let { pid -> posts.firstOrNull { it.id == pid } }
    }
    if (commentPost != null) {
        CommentsBottomSheet(
            post = commentPost,
            commentsState = commentsState,
            profiles = profiles,
            onDismiss = { viewModel.openComments(null) },
            onSendComment = { text -> viewModel.addComment(commentPost.id, text) }
        )
    }
}
