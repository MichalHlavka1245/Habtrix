@file:OptIn(InternalResourceApi::class)

package com.example.habtrix.resources

import kotlin.OptIn
import kotlin.String
import kotlin.collections.MutableMap
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.ResourceContentHash
import org.jetbrains.compose.resources.ResourceItem

private const val MD: String = "composeResources/com.example.habtrix.resources/"

@delegate:ResourceContentHash(177_399_432)
public val Res.drawable.back: DrawableResource by lazy {
      DrawableResource("drawable:back", setOf(
        ResourceItem(setOf(), "${MD}drawable/back.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(1_399_826_753)
public val Res.drawable.bell: DrawableResource by lazy {
      DrawableResource("drawable:bell", setOf(
        ResourceItem(setOf(), "${MD}drawable/bell.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-504_871_944)
public val Res.drawable.chart_no_axes_combined: DrawableResource by lazy {
      DrawableResource("drawable:chart_no_axes_combined", setOf(
        ResourceItem(setOf(), "${MD}drawable/chart_no_axes_combined.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-900_189_204)
public val Res.drawable.check: DrawableResource by lazy {
      DrawableResource("drawable:check", setOf(
        ResourceItem(setOf(), "${MD}drawable/check.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-1_422_749_233)
public val Res.drawable.chevron_down: DrawableResource by lazy {
      DrawableResource("drawable:chevron_down", setOf(
        ResourceItem(setOf(), "${MD}drawable/chevron_down.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-1_340_151_063)
public val Res.drawable.circle_check: DrawableResource by lazy {
      DrawableResource("drawable:circle_check", setOf(
        ResourceItem(setOf(), "${MD}drawable/circle_check.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(2_061_609_513)
public val Res.drawable.circle_user_round: DrawableResource by lazy {
      DrawableResource("drawable:circle_user_round", setOf(
        ResourceItem(setOf(), "${MD}drawable/circle_user_round.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(379_089_144)
public val Res.drawable.compose_multiplatform: DrawableResource by lazy {
      DrawableResource("drawable:compose_multiplatform", setOf(
        ResourceItem(setOf(), "${MD}drawable/compose-multiplatform.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-102_139_117)
public val Res.drawable.cross: DrawableResource by lazy {
      DrawableResource("drawable:cross", setOf(
        ResourceItem(setOf(), "${MD}drawable/cross.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-469_688_267)
public val Res.drawable.folder_sync: DrawableResource by lazy {
      DrawableResource("drawable:folder_sync", setOf(
        ResourceItem(setOf(), "${MD}drawable/folder_sync.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(614_811_181)
public val Res.drawable.moon_icon: DrawableResource by lazy {
      DrawableResource("drawable:moon_icon", setOf(
        ResourceItem(setOf(), "${MD}drawable/moon_icon.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(250_318_945)
public val Res.drawable.otaznik: DrawableResource by lazy {
      DrawableResource("drawable:otaznik", setOf(
        ResourceItem(setOf(), "${MD}drawable/otaznik.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-1_169_031_688)
public val Res.drawable.pencil: DrawableResource by lazy {
      DrawableResource("drawable:pencil", setOf(
        ResourceItem(setOf(), "${MD}drawable/pencil.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-961_525_471)
public val Res.drawable.settings: DrawableResource by lazy {
      DrawableResource("drawable:settings", setOf(
        ResourceItem(setOf(), "${MD}drawable/settings.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(-102_204_414)
public val Res.drawable.sun_color_icon: DrawableResource by lazy {
      DrawableResource("drawable:sun_color_icon", setOf(
        ResourceItem(setOf(), "${MD}drawable/sun_color_icon.xml", -1, -1),
      ))
    }

@delegate:ResourceContentHash(2_065_751_492)
public val Res.drawable.user_group: DrawableResource by lazy {
      DrawableResource("drawable:user_group", setOf(
        ResourceItem(setOf(), "${MD}drawable/user_group.xml", -1, -1),
      ))
    }

@InternalResourceApi
internal fun _collectCommonMainDrawable0Resources(map: MutableMap<String, DrawableResource>) {
  map.put("back", Res.drawable.back)
  map.put("bell", Res.drawable.bell)
  map.put("chart_no_axes_combined", Res.drawable.chart_no_axes_combined)
  map.put("check", Res.drawable.check)
  map.put("chevron_down", Res.drawable.chevron_down)
  map.put("circle_check", Res.drawable.circle_check)
  map.put("circle_user_round", Res.drawable.circle_user_round)
  map.put("compose_multiplatform", Res.drawable.compose_multiplatform)
  map.put("cross", Res.drawable.cross)
  map.put("folder_sync", Res.drawable.folder_sync)
  map.put("moon_icon", Res.drawable.moon_icon)
  map.put("otaznik", Res.drawable.otaznik)
  map.put("pencil", Res.drawable.pencil)
  map.put("settings", Res.drawable.settings)
  map.put("sun_color_icon", Res.drawable.sun_color_icon)
  map.put("user_group", Res.drawable.user_group)
}
