package com.symo.banner

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.symo.banner.data.model.CropSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Banner", appName)
    assertEquals("com.symo.banner", context.packageName)
  }

  @Test
  fun `crop settings string conversion is accurate`() {
    val settings = CropSettings(topPercent = 12.5f, bottomPercent = 8.0f, leftPercent = 3.2f, rightPercent = 3.5f)
    val serialized = settings.toNormalizedString()
    val parsed = CropSettings.fromString(serialized)
    assertEquals(settings.topPercent, parsed.topPercent, 0.01f)
    assertEquals(settings.bottomPercent, parsed.bottomPercent, 0.01f)
    assertEquals(settings.leftPercent, parsed.leftPercent, 0.01f)
    assertEquals(settings.rightPercent, parsed.rightPercent, 0.01f)
  }

  @Test
  fun `android 8 and 9 require WRITE_EXTERNAL_STORAGE runtime permission while android 10+ does not`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val shadowApp = org.robolectric.Shadows.shadowOf(context as android.app.Application)

    // Verify SDK threshold helper
    assertTrue(com.symo.banner.util.ExportHelper.needsWriteExternalStoragePermission(android.os.Build.VERSION_CODES.O))
    assertTrue(com.symo.banner.util.ExportHelper.needsWriteExternalStoragePermission(android.os.Build.VERSION_CODES.P))
    org.junit.Assert.assertFalse(com.symo.banner.util.ExportHelper.needsWriteExternalStoragePermission(android.os.Build.VERSION_CODES.Q))

    // When permission is NOT granted on Android 9 (API 28), hasWriteExternalStoragePermission is false
    shadowApp.denyPermissions(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
    org.junit.Assert.assertFalse(
      com.symo.banner.util.ExportHelper.hasWriteExternalStoragePermission(context, android.os.Build.VERSION_CODES.P)
    )
    // On Android 10+ (API 29+), hasWriteExternalStoragePermission is always true even without permission
    assertTrue(
      com.symo.banner.util.ExportHelper.hasWriteExternalStoragePermission(context, android.os.Build.VERSION_CODES.Q)
    )

    // When permission IS granted on Android 9 (API 28), hasWriteExternalStoragePermission is true
    shadowApp.grantPermissions(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
    assertTrue(
      com.symo.banner.util.ExportHelper.hasWriteExternalStoragePermission(context, android.os.Build.VERSION_CODES.P)
    )
  }

  @Test
  fun `saving bitmap on android 8 and 9 fails safely when permission denied and succeeds on android 9 and 10+ when permitted`() =
    kotlinx.coroutines.test.runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val shadowApp = org.robolectric.Shadows.shadowOf(context as android.app.Application)
      val testBitmap = android.graphics.Bitmap.createBitmap(40, 40, android.graphics.Bitmap.Config.ARGB_8888)

      // 1. Android 9 (API 28) with denied permission -> returns null safely without crashing
      shadowApp.denyPermissions(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
      val deniedUri = com.symo.banner.util.ExportHelper.saveBitmapToGallery(
        context = context,
        bitmap = testBitmap,
        format = com.symo.banner.data.model.ExportFormat.PNG,
        sdkInt = android.os.Build.VERSION_CODES.P
      )
      org.junit.Assert.assertNull(deniedUri)

      // 2. Android 9 (API 28) with granted permission -> writes file and returns non-null URI
      shadowApp.grantPermissions(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
      val grantedPreQUri = com.symo.banner.util.ExportHelper.saveBitmapToGallery(
        context = context,
        bitmap = testBitmap,
        format = com.symo.banner.data.model.ExportFormat.PNG,
        sdkInt = android.os.Build.VERSION_CODES.P
      )
      org.junit.Assert.assertNotNull(grantedPreQUri)

      // 3. Android 10+ (API 29+) via MediaStore without storage permission -> succeeds
      shadowApp.denyPermissions(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
      val mediaStoreUri = com.symo.banner.util.ExportHelper.saveBitmapToGallery(
        context = context,
        bitmap = testBitmap,
        format = com.symo.banner.data.model.ExportFormat.JPG,
        sdkInt = android.os.Build.VERSION_CODES.Q
      )
      org.junit.Assert.assertNotNull(mediaStoreUri)
    }

  @Test
  fun `incomplete last row of 5 images in 3 columns is horizontally centered and hit-testable`() =
    kotlinx.coroutines.test.runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val tempFiles = (1..5).map { idx ->
        val file = java.io.File(context.cacheDir, "test_img_$idx.png")
        val bmp = android.graphics.Bitmap.createBitmap(100, 160, android.graphics.Bitmap.Config.ARGB_8888)
        java.io.FileOutputStream(file).use { out ->
          bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        file.absolutePath
      }

      val result = com.symo.banner.util.BannerComposerEngine.createBannerWithGeometry(
        imagePaths = tempFiles,
        cropSettings = CropSettings(0f, 0f, 0f, 0f),
        config = com.symo.banner.util.BannerComposerEngine.CompositionConfig(
          columns = 3,
          spacingPx = 20,
          outerMarginPx = 30,
          isPreview = true,
          maxCanvasWidth = 900,
          centerLastRow = true,
          textOverlayConfig = com.symo.banner.data.model.TextOverlayConfig(
            mode = com.symo.banner.data.model.TextOverlayMode.PER_IMAGE,
            perImageTexts = mapOf(tempFiles[0] to "199 ر.س", tempFiles[4] to "خصم")
          )
        )
      )

      org.junit.Assert.assertNotNull(result)
      val geometry = result!!.geometry
      assertEquals(5, geometry.cells.size)

      // Last row has 2 cells (indices 3 and 4). Left margin of cell 3 should equal right margin of cell 4
      val leftGap = geometry.cells[3].left
      val rightGap = geometry.width - geometry.cells[4].right
      assertEquals(leftGap, rightGap)
      assertTrue(leftGap > geometry.cells[0].left)

      // Hit testing at center of cell 4 should return index 4
      val hitX = (geometry.cells[4].left + geometry.cells[4].right) / 2f
      val hitY = (geometry.cells[4].top + geometry.cells[4].bottom) / 2f
      val hitIdx = com.symo.banner.util.BannerComposerEngine.findImageIndexAtGeometryCoord(hitX, hitY, geometry)
      assertEquals(4, hitIdx)

      result.bitmap.recycle()
      tempFiles.forEach { java.io.File(it).delete() }
    }
}

