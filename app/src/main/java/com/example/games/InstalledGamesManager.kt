package com.example.games

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build

data class InstalledGameApp(
  val packageName: String,
  val displayName: String,
  val icon: Drawable?,
  val isCategorizedGame: Boolean,
)

data class FeaturedGameShortcut(
  val title: String,
  val subtitle: String,
  val packageNames: List<String>,
  val primaryStorePackage: String,
  val installedApp: InstalledGameApp?,
)

data class DeviceGamesSnapshot(
  val featuredGames: List<FeaturedGameShortcut>,
  val detectedGames: List<InstalledGameApp>,
  val otherLaunchableApps: List<InstalledGameApp>,
)

class InstalledGamesManager(private val context: Context) {

  fun loadInstalledGames(): DeviceGamesSnapshot {
    val pm = context.packageManager
    val launcherIntent =
      Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }

    val resolved =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(
          launcherIntent,
          PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
        )
      } else {
        @Suppress("DEPRECATION") pm.queryIntentActivities(launcherIntent, 0)
      }

    val seenPackages = HashSet<String>()
    val detectedGames = mutableListOf<InstalledGameApp>()
    val otherApps = mutableListOf<InstalledGameApp>()

    for (info in resolved) {
      val activityInfo = info.activityInfo ?: continue
      val pkg = activityInfo.packageName ?: continue
      if (pkg == context.packageName || !seenPackages.add(pkg)) continue

      val appInfo = activityInfo.applicationInfo
      val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
      val icon = runCatching { info.loadIcon(pm) }.getOrNull()
      val isGame = isGameApplication(pkg, appInfo)

      val item =
        InstalledGameApp(
          packageName = pkg,
          displayName = label,
          icon = icon,
          isCategorizedGame = isGame,
        )
      if (isGame) {
        detectedGames.add(item)
      } else {
        otherApps.add(item)
      }
    }

    val sortedGames = detectedGames.sortedBy { it.displayName.lowercase() }
    val sortedOthers = otherApps.sortedBy { it.displayName.lowercase() }
    val allMap = (sortedGames + sortedOthers).associateBy { it.packageName }

    val featured =
      FEATURED_GAME_SPECS.map { spec ->
        val installed = spec.packageNames.firstNotNullOfOrNull { allMap[it] }
        FeaturedGameShortcut(
          title = spec.title,
          subtitle = spec.subtitle,
          packageNames = spec.packageNames,
          primaryStorePackage = spec.packageNames.first(),
          installedApp = installed,
        )
      }

    return DeviceGamesSnapshot(
      featuredGames = featured,
      detectedGames = sortedGames,
      otherLaunchableApps = sortedOthers,
    )
  }

  fun launchApp(packageName: String): Boolean {
    val pm = context.packageManager
    val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(launchIntent)
        true
      }
      .getOrDefault(false)
  }

  fun openPlayStoreListing(packageName: String): Boolean {
    val marketIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val startedMarket = runCatching { context.startActivity(marketIntent) }.isSuccess
    if (startedMarket) return true

    val webIntent =
      Intent(
          Intent.ACTION_VIEW,
          Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
        )
        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    return runCatching { context.startActivity(webIntent) }.isSuccess
  }

  fun isGameApplication(packageName: String, appInfo: ApplicationInfo?): Boolean {
    if (KNOWN_GAME_PACKAGES.any { packageName.equals(it, ignoreCase = true) } ||
      KNOWN_GAME_PREFIXES.any { packageName.startsWith(it, ignoreCase = true) }
    ) {
      return true
    }
    if (appInfo == null) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
      appInfo.category == ApplicationInfo.CATEGORY_GAME
    ) {
      return true
    }
    @Suppress("DEPRECATION")
    return (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
  }

  private data class FeaturedGameSpec(
    val title: String,
    val subtitle: String,
    val packageNames: List<String>,
  )

  companion object {
    private val FEATURED_GAME_SPECS =
      listOf(
        FeaturedGameSpec(
          title = "Roblox",
          subtitle = "Mundos multijugador y aventuras",
          packageNames = listOf("com.roblox.client"),
        ),
        FeaturedGameSpec(
          title = "Free Fire / MAX",
          subtitle = "Battle Royale en tiempo real",
          packageNames = listOf("com.dts.freefireth", "com.dts.freefiremax"),
        ),
        FeaturedGameSpec(
          title = "Minecraft",
          subtitle = "Construcción y supervivencia",
          packageNames = listOf("com.mojang.minecraftpe"),
        ),
        FeaturedGameSpec(
          title = "Call of Duty Mobile",
          subtitle = "Acción multijugador FPS",
          packageNames = listOf("com.activision.callofduty.shooter", "com.garena.game.codm"),
        ),
      )

    val KNOWN_GAME_PACKAGES =
      setOf(
        "com.roblox.client",
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.mojang.minecraftpe",
        "com.activision.callofduty.shooter",
        "com.garena.game.codm",
        "com.tencent.ig",
        "com.pubg.imobile",
        "com.supercell.brawlstars",
        "com.supercell.clashroyale",
        "com.supercell.clashofclans",
        "com.innersloth.spacemafia",
        "com.kiloo.subwaysurf",
        "com.robtopx.geometryjump",
        "com.epicgames.fortnite",
        "com.mobile.legends",
        "com.ea.gp.fifamobile",
      )

    private val KNOWN_GAME_PREFIXES =
      listOf(
        "com.dts.freefire",
        "com.supercell.",
        "com.gameloft.",
        "com.miHoYo.",
        "com.HoYoverse.",
      )
  }
}
