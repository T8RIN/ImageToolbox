# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
-keepclassmembers class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator CREATOR;
}

-keep class org.tartarus.snowball.** { *; }

# These type names are part of the existing filter parameter format.
# Filter instances themselves are restored by the generated KSP registry.
-keepnames class com.t8rin.imagetoolbox.core.filters.domain.model.params.**
-keepnames class com.t8rin.imagetoolbox.core.filters.domain.model.enums.**
-keepnames class com.t8rin.imagetoolbox.core.filters.domain.model.FilterValueWrapper
-keep class com.t8rin.imagetoolbox.core.domain.model.ColorModel { *; }
-keepnames class com.t8rin.imagetoolbox.core.domain.model.GradientPalette
-keepnames class com.t8rin.imagetoolbox.core.domain.model.IntegerSize
-keepnames class kotlin.Pair
-keepnames class kotlin.Triple
-keepnames class kotlin.Unit
-keepnames class com.t8rin.imagetoolbox.core.domain.utils.Quad

# createFilter uses a Java proxy and checks these method names.
-keep interface com.t8rin.imagetoolbox.core.filters.domain.model.Filter {
    public java.lang.Object getValue();
}
-keep interface com.t8rin.imagetoolbox.core.filters.domain.model.Filter$NativeStackBlur
-keepclassmembers interface com.t8rin.imagetoolbox.core.domain.model.VisibilityOwner {
    public boolean isVisible();
}

# Please add these rules to your existing keep rules in order to suppress warnings.
# This is generated automatically by the Android Gradle plugin.
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE

-keep class org.beyka.tiffbitmapfactory.**{ *; }

# The cipher catalog discovers all provider algorithms dynamically.
-keep class org.bouncycastle.jcajce.provider.** { *; }
-keep class org.bouncycastle.jce.provider.** { *; }

-dontwarn com.google.re2j.Matcher
-dontwarn com.google.re2j.Pattern

# Enum names are persisted in settings, presets and projects.
-keepnames enum com.t8rin.imagetoolbox.**
-keepclassmembers,allowoptimization enum com.t8rin.imagetoolbox.** {
    public static final ** *;
}

# LiteRT-LM accesses these Java classes and members through JNI.
-keep class com.google.ai.edge.litertlm.** { *; }

-keep class com.google.firebase.crashlytics.** { *; }
-keep class com.google.firebase.analytics.** { *; }

# The PDF viewer accesses these private fields through reflection.
-keep,allowoptimization class androidx.pdf.view.ToolBoxView {
    private com.google.android.material.floatingactionbutton.FloatingActionButton editButton;
}
-keep,allowoptimization class androidx.pdf.view.fastscroll.FastScrollDrawer {
    private android.text.TextPaint textPaint;
}

# Moshi reflective adapters need generic signatures in release.
-keepattributes Signature
-keepattributes *Annotation*
-keep class kotlin.Metadata { *; }

# Moshi reflects image export preset models when saving/loading presets.
-keep class com.t8rin.imagetoolbox.core.domain.image.model.ImageExportProfiles { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.ImageExportProfile { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.Preset { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.Preset$* { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.ResizeType { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.ResizeType$* { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.Quality { *; }
-keep class com.t8rin.imagetoolbox.core.domain.image.model.Quality$* { *; }
-keep class com.t8rin.imagetoolbox.core.domain.model.IntegerSize { *; }
-keep class com.t8rin.imagetoolbox.core.data.json.PresetJson { *; }
-keep class com.t8rin.imagetoolbox.core.data.json.ResizeTypeJson { *; }
-keep class com.t8rin.imagetoolbox.core.data.json.ImageScaleModeJson { *; }

# Moshi reflects PDF crop presets and their rectangle bounds.
-keep class com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCropPresets { *; }
-keep class com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCropPreset { *; }
-keep class com.t8rin.imagetoolbox.core.domain.model.RectModel { *; }

# Moshi reflects saved video filter chains and frame styles.
-keep class com.t8rin.imagetoolbox.feature.video_tools.data.StoredVideoFilterLibrary { *; }
-keep class com.t8rin.imagetoolbox.feature.video_tools.data.StoredVideoFilter { *; }
-keep class com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter { *; }
-keep class com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter$ChromaKey { *; }
-keep class com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter$Heatmap { *; }
-keep class com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model.VideoFrameStyle* { *; }
-keep enum com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter$Type { *; }
-keep class com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams$Filters$Lut { *; }

# Only the parameter types used by video templates are read by Moshi.
-keep enum com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.BilaterialBlurParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.BloomParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.BulgeDistortionParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.ColorBalanceParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.CrosshatchParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.CrtCurvatureParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.DilationParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.ErodeParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.FalseColorParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.FilmGrainParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.GaussianBlurParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.GlassSphereRefractionParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.GlitchParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.GrayscaleParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.HazeParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.KaleidoscopeParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.LevelsParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.MonochromeParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.MotionBlurParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.RadialTiltShiftParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.SaturationParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.SphereRefractionParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.SwirlDistortionParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.ToonParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.VHSParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.VignetteParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.WhiteBalanceParams { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.params.ZoomBlurParams { *; }

# Moshi reflects the saved appearance of Screenshot Framing and Code Preview.
-keep class com.t8rin.imagetoolbox.feature.screenshot_framing.presentation.model.ScreenshotFramingStyle { *; }
-keep class com.t8rin.imagetoolbox.feature.screenshot_framing.presentation.model.ScreenshotFramingStyles { *; }
-keep class com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewStyle { *; }
-keep class com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewStyles { *; }
-keep class com.t8rin.imagetoolbox.feature.watermarking.presentation.model.WatermarkStyle { *; }
-keep class com.t8rin.imagetoolbox.feature.watermarking.presentation.model.WatermarkStyles { *; }
-keep class com.t8rin.imagetoolbox.feature.watermarking.domain.DigitalParams { *; }

# Moshi reflects saved EXIF templates.
-keep class com.t8rin.imagetoolbox.feature.delete_exif.presentation.screenLogic.ExifTemplates { *; }

# Moshi reflects polymorphic settings and default markup text styles.
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType$* { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior$* { *; }
-keep class com.t8rin.imagetoolbox.core.domain.model.HashingType { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerTextDefaults { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerOutline { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerTextGeometricTransform { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerDropShadow { *; }

# Moshi reflects semantic search preferences and custom categories.
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.SemanticSearchSettings { *; }
-keep class com.t8rin.imagetoolbox.core.settings.domain.model.CustomSemanticSearchCategory { *; }

# Moshi reflects app history/statistics models for recent tools.
-keep class com.t8rin.imagetoolbox.core.domain.history.model.LastUsedTool { *; }
-keep class com.t8rin.imagetoolbox.core.domain.history.model.AppUsageStatistics { *; }
-keep class com.t8rin.imagetoolbox.core.data.history.LastUsedTools { *; }
-keep class com.t8rin.imagetoolbox.core.data.history.SavedFormatCounters { *; }

# Moshi also reflects models persisted through ObjectSaver.
-keep class com.t8rin.imagetoolbox.core.domain.model.CipherType { *; }
-keep class com.t8rin.imagetoolbox.core.domain.model.GradientFill { *; }
-keep class com.t8rin.imagetoolbox.core.ui.widget.modifier.HelperGridParams { *; }
-keep class com.t8rin.imagetoolbox.core.ui.widget.color_picker.FavoriteColors { *; }
-keep class com.t8rin.imagetoolbox.feature.image_stitch.domain.SavableCombiningParams { *; }
-keep class com.t8rin.imagetoolbox.feature.ai_tools.domain.model.SavableNeuralParams { *; }
-keep class com.t8rin.imagetoolbox.feature.ai_tools.domain.model.GenerationInfo { *; }
-keep class com.t8rin.imagetoolbox.feature.ai_tools.domain.model.DiffusionOptions { *; }
-keep class com.t8rin.neural_tools.diffusion.DiffusionParams { *; }
-keep class com.t8rin.neural_tools.diffusion.OutpaintMargins { *; }
-keep class com.t8rin.imagetoolbox.feature.ai_tools.domain.model.DepthParams { *; }
-keep class com.t8rin.imagetoolbox.collage_maker.domain.CollageParams { *; }
-keep class com.t8rin.imagetoolbox.collage_maker.domain.CollageLibrary { *; }
-keep class com.t8rin.imagetoolbox.collage_maker.domain.CollageStyle { *; }
-keep class com.t8rin.imagetoolbox.collage_maker.domain.SavedCollageStyle { *; }
-keep class com.t8rin.imagetoolbox.feature.draw.domain.DrawOnBackgroundParams { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupLayersParams { *; }
-keep class com.t8rin.imagetoolbox.image_splitting.domain.SavableSplitParams { *; }

# Moshi reflects markup project snapshots.
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.MarkupProjectFile { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.EditorSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.BackgroundSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.LayerSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.PositionSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.TextSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.TextSpanSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.PictureSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.ShapeSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.FontSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.OutlineSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.TextGeometricTransformSnapshot { *; }
-keep class com.t8rin.imagetoolbox.feature.markup_layers.data.project.DropShadowSnapshot { *; }
-keep enum com.t8rin.imagetoolbox.feature.markup_layers.data.project.BackgroundType { *; }
-keep enum com.t8rin.imagetoolbox.feature.markup_layers.data.project.LayerSnapshotType { *; }
-keep enum com.t8rin.imagetoolbox.feature.markup_layers.data.project.FontSnapshotType { *; }

# Moshi reflects collage project snapshots.
-keep class com.t8rin.imagetoolbox.collage_maker.data.project.CollageProjectFile { *; }
-keep class com.t8rin.imagetoolbox.collage_maker.data.project.CollageProjectSnapshotFile { *; }
-keep class com.t8rin.imagetoolbox.collage_maker.data.project.CollageProjectAspectRatio { *; }
-keep class com.t8rin.collages.model.CollageState { *; }
-keep class com.t8rin.collages.model.CollageImageState { *; }
-keep class com.t8rin.collages.model.CollageDesign { *; }
-keep class com.t8rin.collages.model.CollageSlot { *; }
-keep class com.t8rin.collages.model.CollagePoint { *; }
-keep class com.t8rin.collages.model.CollageSlotStyle { *; }
-keep enum com.t8rin.collages.model.CollageTransition { *; }

# Shader JSON DTOs are private and read by Moshi.
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.shader.ShaderPresetJson { *; }
-keep class com.t8rin.imagetoolbox.core.filters.domain.model.shader.ShaderParamJson { *; }

# coil-resvg uses JNA/Uniffi generated names at runtime.
-keep class com.hashsequence.coilresvg.** { *; }
-keep class com.sun.jna.** { *; }
-dontwarn java.awt.Component
-dontwarn java.awt.GraphicsEnvironment
-dontwarn java.awt.HeadlessException
-dontwarn java.awt.Window

-dontwarn javax.naming.NamingEnumeration
-dontwarn javax.naming.NamingException
-dontwarn javax.naming.directory.Attribute
-dontwarn javax.naming.directory.Attributes
-dontwarn javax.naming.directory.DirContext
-dontwarn javax.naming.directory.InitialDirContext
-dontwarn javax.naming.directory.SearchControls
-dontwarn javax.naming.directory.SearchResult

-assumevalues public class androidx.compose.runtime.ComposeRuntimeFlags {
    static boolean isLinkBufferComposerEnabled return true;
}