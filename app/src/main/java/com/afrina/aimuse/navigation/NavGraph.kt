package com.afrina.aimuse.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.afrina.aimuse.ui.screens.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

sealed class Screen(val route: String) {
    data object Welcome : Screen("welcome")
    data object Dashboard : Screen("dashboard")
    data object CharacterProfile : Screen("character_profile")
    data object AvatarStudio : Screen("avatar_studio")
    data object Wardrobe : Screen("wardrobe")
    data object BeautyStudio : Screen("beauty_studio")
    data object AiChat : Screen("ai_chat")
    data object Voice : Screen("voice")
    data object History : Screen("history")
    data object ContentCreation : Screen("content_creation")
    data object Education : Screen("education")
    data object Settings : Screen("settings")
    data object TaskCoordinator : Screen("task_coordinator")
    data object AgentFactory : Screen("agent_factory")
    data object Integrations : Screen("integrations")
}

@Composable
fun AfrinaNavGraph(navController: NavHostController, viewModel: AfrinaViewModel) {
    NavHost(navController = navController, startDestination = Screen.Welcome.route) {
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onEnterStudio = { navController.navigate(Screen.Dashboard.route) }
            )
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable(Screen.CharacterProfile.route) {
            CharacterProfileScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.AvatarStudio.route) {
            AvatarStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Wardrobe.route) {
            WardrobeScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.BeautyStudio.route) {
            BeautyStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.AiChat.route) {
            AiChatScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Voice.route) {
            VoiceScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.History.route) {
            ConversationHistoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.ContentCreation.route) {
            ContentCreationScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Education.route) {
            EducationScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.TaskCoordinator.route) {
            TaskCoordinatorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.AgentFactory.route) {
            AgentFactoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Integrations.route) {
            IntegrationsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
