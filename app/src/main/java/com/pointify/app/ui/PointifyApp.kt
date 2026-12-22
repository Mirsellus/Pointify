package com.pointify.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pointify.app.ui.player.MiniPlayer
import com.pointify.app.ui.player.NowPlayingScreen
import com.pointify.app.ui.screens.AlbumDetailScreen
import com.pointify.app.ui.screens.AlbumDetailViewModel
import com.pointify.app.ui.screens.AlbumsScreen
import com.pointify.app.ui.screens.ArtistDetailScreen
import com.pointify.app.ui.screens.ArtistDetailViewModel
import com.pointify.app.ui.screens.ArtistsScreen
import com.pointify.app.ui.screens.PlaylistDetailScreen
import com.pointify.app.ui.screens.PlaylistDetailViewModel
import com.pointify.app.ui.screens.PlaylistsScreen
import com.pointify.app.ui.screens.SongsScreen

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    data object Songs : Tab("songs", "Songs", Icons.Outlined.MusicNote)
    data object Albums : Tab("albums", "Albums", Icons.Outlined.Album)
    data object Artists : Tab("artists", "Artists", Icons.Outlined.Person)
    data object Playlists : Tab("playlists", "Playlists", Icons.Outlined.LibraryMusic)
}

private const val ROUTE_NOW_PLAYING = "nowPlaying"
private const val ROUTE_PLAYLIST_DETAIL = "playlist"
private const val ROUTE_ALBUM_DETAIL = "album"
private const val ROUTE_ARTIST_DETAIL = "artist"
private val tabs = listOf(Tab.Songs, Tab.Albums, Tab.Artists, Tab.Playlists)

@Composable
fun PointifyApp() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showChrome = currentRoute != ROUTE_NOW_PLAYING

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showChrome,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                Column {
                    MiniPlayer(onClick = { nav.navigate(ROUTE_NOW_PLAYING) })
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = backStack?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Songs.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Tab.Songs.route) { SongsScreen() }
            composable(Tab.Albums.route) {
                AlbumsScreen(onOpenAlbum = { id ->
                    nav.navigate("$ROUTE_ALBUM_DETAIL/$id")
                })
            }
            composable(Tab.Artists.route) {
                ArtistsScreen(onOpenArtist = { name ->
                    nav.navigate("$ROUTE_ARTIST_DETAIL/${android.net.Uri.encode(name)}")
                })
            }
            composable(
                route = "$ROUTE_ALBUM_DETAIL/{${AlbumDetailViewModel.ARG_ID}}",
                arguments = listOf(navArgument(AlbumDetailViewModel.ARG_ID) {
                    type = NavType.LongType
                })
            ) {
                AlbumDetailScreen(onBack = { nav.popBackStack() })
            }
            composable(
                route = "$ROUTE_ARTIST_DETAIL/{${ArtistDetailViewModel.ARG_NAME}}",
                arguments = listOf(navArgument(ArtistDetailViewModel.ARG_NAME) {
                    type = NavType.StringType
                })
            ) {
                ArtistDetailScreen(onBack = { nav.popBackStack() })
            }
            composable(Tab.Playlists.route) {
                PlaylistsScreen(onOpenPlaylist = { id ->
                    nav.navigate("$ROUTE_PLAYLIST_DETAIL/$id")
                })
            }
            composable(
                route = "$ROUTE_PLAYLIST_DETAIL/{${PlaylistDetailViewModel.ARG_ID}}",
                arguments = listOf(navArgument(PlaylistDetailViewModel.ARG_ID) {
                    type = NavType.LongType
                })
            ) {
                PlaylistDetailScreen(onBack = { nav.popBackStack() })
            }
            composable(ROUTE_NOW_PLAYING) {
                NowPlayingScreen(onClose = { nav.popBackStack() })
            }
        }
    }
}
