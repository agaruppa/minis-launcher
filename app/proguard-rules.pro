# Keep NotificationListenerService, AccessibilityService, and Room entities/database
-keep class io.github.agaruppa.minislauncher.service.MediaNotificationListener { *; }
-keep class io.github.agaruppa.minislauncher.service.ScreenLockAccessibilityService { *; }
-keep class io.github.agaruppa.minislauncher.data.db.** { *; }
-keep class io.github.agaruppa.minislauncher.data.model.FavoriteApp { *; }
-keep class io.github.agaruppa.minislauncher.data.model.SearchHistoryEntry { *; }
-keep class io.github.agaruppa.minislauncher.data.model.TodoTask { *; }
-keep class io.github.agaruppa.minislauncher.data.model.HomeFolder { *; }
-keep class io.github.agaruppa.minislauncher.data.model.FolderApp { *; }
-keep class io.github.agaruppa.minislauncher.data.model.HomeShortcut { *; }

# Keep Compose root view class name for WidgetOverflowPolicy.isComposeRootView
-keepnames class androidx.compose.ui.platform.AndroidComposeView
