/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.ksp.annotations.GenerateFilterValues

@GenerateFilterValues
interface VideoFilter<Value : Filter.ParameterValue> : Filter<Value> {

    interface AcesHillToneMapping : VideoFilter<AcesHillToneMapping.Value> {
        interface Value : Filter.AcesHillToneMapping.Value
    }

    interface Achromatomaly : VideoFilter<Achromatomaly.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Achromatopsia : VideoFilter<Achromatopsia.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface AdaptiveBinarization : VideoFilter<AdaptiveBinarization.Value> {
        interface Value : Filter.AdaptiveBinarization.Value
    }

    interface AdaptiveBlur : VideoFilter<AdaptiveBlur.Value> {
        interface Value : Filter.AdaptiveBlur.Value
    }

    interface AgxToneMapping : VideoFilter<AgxToneMapping.Value> {
        interface Value : Filter.AgxToneMapping.Value
    }

    interface Amatorka : VideoFilter<Amatorka.Value> {
        interface Value : Filter.Amatorka.Value
    }

    interface Anaglyph : VideoFilter<Anaglyph.Value> {
        interface Value : Filter.Anaglyph.Value
    }

    interface AnamorphicStreaks : VideoFilter<AnamorphicStreaks.Value> {
        interface Value : Filter.AnamorphicStreaks.Value
    }

    interface Arc : VideoFilter<Arc.Value> {
        interface Value : Filter.Arc.Value
    }

    interface Autumn : VideoFilter<Autumn.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface AutumnTones : VideoFilter<AutumnTones.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface BayerEightDithering : VideoFilter<BayerEightDithering.Value> {
        interface Value : Filter.BayerEightDithering.Value
    }

    interface BayerFourDithering : VideoFilter<BayerFourDithering.Value> {
        interface Value : Filter.BayerFourDithering.Value
    }

    interface BayerSixteenDithering : VideoFilter<BayerSixteenDithering.Value> {
        interface Value : Filter.BayerSixteenDithering.Value
    }

    interface BayerThreeDithering : VideoFilter<BayerThreeDithering.Value> {
        interface Value : Filter.BayerThreeDithering.Value
    }

    interface BayerTwoDithering : VideoFilter<BayerTwoDithering.Value> {
        interface Value : Filter.BayerTwoDithering.Value
    }

    interface BilateralBlur : VideoFilter<BilateralBlur.Value> {
        interface Value : Filter.BilaterialBlur.Value
    }

    interface BlackAndWhite : VideoFilter<BlackAndWhite.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface BlackHat : VideoFilter<BlackHat.Value> {
        interface Value : Filter.BlackHat.Value
    }

    interface BleachBypass : VideoFilter<BleachBypass.Value> {
        interface Value : Filter.BleachBypass.Value
    }

    interface BlockGlitch : VideoFilter<BlockGlitch.Value> {
        interface Value : Filter.BlockGlitch.Value
    }

    interface Bloom : VideoFilter<Bloom.Value> {
        interface Value : Filter.Bloom.Value
    }

    interface BlueNoiseDithering : VideoFilter<BlueNoiseDithering.Value> {
        interface Value : Filter.BlueNoiseDithering.Value
    }

    interface Bokeh : VideoFilter<Bokeh.Value> {
        interface Value : Filter.Bokeh.Value
    }

    interface BokehLights : VideoFilter<BokehLights.Value> {
        interface Value : Filter.BokehLights.Value
    }

    interface Bone : VideoFilter<Bone.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface BoxBlur : VideoFilter<BoxBlur.Value> {
        interface Value : Filter.BoxBlur.Value
    }

    interface Brightness : VideoFilter<Brightness.Value> {
        interface Value : Filter.Brightness.Value
    }

    interface BrokenCells : VideoFilter<BrokenCells.Value> {
        interface Value : Filter.BrokenCells.Value
    }

    interface BrokenGlass : VideoFilter<BrokenGlass.Value> {
        interface Value : Filter.BrokenGlass.Value
    }

    interface Browni : VideoFilter<Browni.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Bulge : VideoFilter<Bulge.Value> {
        interface Value : Filter.BulgeDistortion.Value
    }

    interface Candlelight : VideoFilter<Candlelight.Value> {
        interface Value : Filter.Candlelight.Value
    }

    interface CaramelDarkness : VideoFilter<CaramelDarkness.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Celluloid : VideoFilter<Celluloid.Value> {
        interface Value : Filter.Celluloid.Value
    }

    interface Cga : VideoFilter<Cga.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface ChannelDelay : VideoFilter<ChannelDelay.Value> {
        interface Value : Filter.ParameterValue {
            val trailPersistence: Int
            val balance: Int
        }
    }

    interface ChannelMix : VideoFilter<ChannelMix.Value> {
        interface Value : Filter.ChannelMix.Value
    }

    interface Charcoal : VideoFilter<Charcoal.Value> {
        interface Value : Filter.ParameterValue {
            val granularity: Int
            val lowlightCrossover: Int
        }
    }

    interface ChromaKey : VideoFilter<ChromaKey.Value> {
        interface Value : Filter.ParameterValue {
            val key: Int
            val tolerance: Int
            val softness: Int
            val spill: Int
            val color: Int
            val crop: Boolean
            val background: FileModel
        }
    }

    interface ChromaticAberration : VideoFilter<ChromaticAberration.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Chrome : VideoFilter<Chrome.Value> {
        interface Value : Filter.Chrome.Value
    }

    interface CinemaScope : VideoFilter<CinemaScope.Value> {
        interface Value : Filter.ParameterValue {
            val height: Int
            val opacity: Int
        }
    }

    interface Cinematic : VideoFilter<Cinematic.Value> {
        interface Value : Filter.AcesFilmicToneMapping.Value
    }

    interface CircleBlur : VideoFilter<CircleBlur.Value> {
        interface Value : Filter.CircleBlur.Value
    }

    interface CirclePixelation : VideoFilter<CirclePixelation.Value> {
        interface Value : Filter.CirclePixelation.Value
    }

    interface CircularMirror : VideoFilter<CircularMirror.Value> {
        interface Value : Filter.CircularMirror.Value
    }

    interface Cividis : VideoFilter<Cividis.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Closing : VideoFilter<Closing.Value> {
        interface Value : Filter.Closing.Value
    }

    interface Clustered2x2Dithering : VideoFilter<Clustered2x2Dithering.Value> {
        interface Value : Filter.Clustered2x2Dithering.Value
    }

    interface Clustered4x4Dithering : VideoFilter<Clustered4x4Dithering.Value> {
        interface Value : Filter.Clustered4x4Dithering.Value
    }

    interface Clustered8x8Dithering : VideoFilter<Clustered8x8Dithering.Value> {
        interface Value : Filter.Clustered8x8Dithering.Value
    }

    interface ClusteredDotDithering : VideoFilter<ClusteredDotDithering.Value> {
        interface Value : Filter.ClusteredDotDithering.Value
    }

    interface CmykPress : VideoFilter<CmykPress.Value> {
        interface Value : Filter.CmykPress.Value
    }

    interface CodaChrome : VideoFilter<CodaChrome.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Coffee : VideoFilter<Coffee.Value> {
        interface Value : Filter.Coffee.Value
    }

    interface ColorBalance : VideoFilter<ColorBalance.Value> {
        interface Value : Filter.ColorBalance.Value
    }

    interface ColorExplosion : VideoFilter<ColorExplosion.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface ColorHalftone : VideoFilter<ColorHalftone.Value> {
        interface Value : Filter.ColorHalftone.Value
    }

    interface ColorMatrix3x3 : VideoFilter<ColorMatrix3x3.Value> {
        interface Value : Filter.ColorMatrix3x3.Value
    }

    interface ColorOverlay : VideoFilter<ColorOverlay.Value> {
        interface Value : Filter.ColorOverlay.Value
    }

    interface ColorPoster : VideoFilter<ColorPoster.Value> {
        interface Value : Filter.ColorPoster.Value
    }

    interface ColorSpillSuppression : VideoFilter<ColorSpillSuppression.Value> {
        interface Value : Filter.ColorSpillSuppression.Value
    }

    interface ColorfulSwirl : VideoFilter<ColorfulSwirl.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface ColumnStreak : VideoFilter<ColumnStreak.Value> {
        interface Value : Filter.ColumnStreak.Value
    }

    interface ConcentricCircleBreaks : VideoFilter<ConcentricCircleBreaks.Value> {
        interface Value : Filter.ConcentricCircleBreaks.Value
    }

    interface ConcentricSquareBreaks : VideoFilter<ConcentricSquareBreaks.Value> {
        interface Value : Filter.ConcentricSquareBreaks.Value
    }

    interface Contour : VideoFilter<Contour.Value> {
        interface Value : Filter.Contour.Value
    }

    interface Contrast : VideoFilter<Contrast.Value> {
        interface Value : Filter.Contrast.Value
    }

    interface Convolution3x3 : VideoFilter<Convolution3x3.Value> {
        interface Value : Filter.Convolution3x3.Value
    }

    interface Cool : VideoFilter<Cool.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface CoolVariant : VideoFilter<CoolVariant.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface CrossBlur : VideoFilter<CrossBlur.Value> {
        interface Value : Filter.CrossBlur.Value
    }

    interface CrossPixelation : VideoFilter<CrossPixelation.Value> {
        interface Value : Filter.CrossPixelation.Value
    }

    interface CrossProcess : VideoFilter<CrossProcess.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val tint: Int
        }
    }

    interface Crosshatch : VideoFilter<Crosshatch.Value> {
        interface Value : Filter.Crosshatch.Value
    }

    interface CrosshatchMatrixDithering : VideoFilter<CrosshatchMatrixDithering.Value> {
        interface Value : Filter.CrosshatchMatrixDithering.Value
    }

    interface CrtCurvature : VideoFilter<CrtCurvature.Value> {
        interface Value : Filter.CrtCurvature.Value
    }

    interface CubeLut : VideoFilter<CubeLut.Value> {
        interface Value : Filter.CubeLut.Value
    }

    interface Cutout : VideoFilter<Cutout.Value> {
        interface Value : Filter.ParameterValue {
            val levels: Int
            val edgeSimplicity: Int
        }
    }

    interface Cyberpunk : VideoFilter<Cyberpunk.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface DayForNight : VideoFilter<DayForNight.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val highlights: Int
        }
    }

    interface DeepGreen : VideoFilter<DeepGreen.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface DeepPurple : VideoFilter<DeepPurple.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Dehaze : VideoFilter<Dehaze.Value> {
        interface Value : Filter.Dehaze.Value
    }

    interface Deinterlace : VideoFilter<Deinterlace.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
            val field: Int
        }
    }

    interface Denoise : VideoFilter<Denoise.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
            val radius: Int
        }
    }

    interface Despeckle : VideoFilter<Despeckle.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Desqueeze : VideoFilter<Desqueeze.Value> {
        interface Value : Filter.Desqueeze.Value
    }

    interface Deutaromaly : VideoFilter<Deutaromaly.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Deuteranopia : VideoFilter<Deuteranopia.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface DiagonalLinesDithering : VideoFilter<DiagonalLinesDithering.Value> {
        interface Value : Filter.DiagonalLinesDithering.Value
    }

    interface DiamondDithering : VideoFilter<DiamondDithering.Value> {
        interface Value : Filter.DiamondDithering.Value
    }

    interface DiamondPixelation : VideoFilter<DiamondPixelation.Value> {
        interface Value : Filter.DiamondPixelation.Value
    }

    interface Diffuse : VideoFilter<Diffuse.Value> {
        interface Value : Filter.Diffuse.Value
    }

    interface DigitalCode : VideoFilter<DigitalCode.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Dilation : VideoFilter<Dilation.Value> {
        interface Value : Filter.Dilation.Value
    }

    interface DistortPerspective : VideoFilter<DistortPerspective.Value> {
        interface Value : Filter.DistortPerspective.Value
    }

    interface DoG : VideoFilter<DoG.Value> {
        interface Value : Filter.DoG.Value
    }

    interface DropBlues : VideoFilter<DropBlues.Value> {
        interface Value : Filter.DropBlues.Value
    }

    interface Droste : VideoFilter<Droste.Value> {
        interface Value : Filter.ParameterValue {
            val iterations: Int
            val scale: Int
        }
    }

    interface Echo : VideoFilter<Echo.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface EdgyAmber : VideoFilter<EdgyAmber.Value> {
        interface Value : Filter.EdgyAmber.Value
    }

    interface ElectricGradient : VideoFilter<ElectricGradient.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Emboss : VideoFilter<Emboss.Value> {
        interface Value : Filter.Emboss.Value
    }

    interface Engrave : VideoFilter<Engrave.Value> {
        interface Value : Filter.ParameterValue {
            val density: Int
            val edges: Int
        }
    }

    interface EnhancedCirclePixelation : VideoFilter<EnhancedCirclePixelation.Value> {
        interface Value : Filter.EnhancedCirclePixelation.Value
    }

    interface EnhancedDiamondPixelation : VideoFilter<EnhancedDiamondPixelation.Value> {
        interface Value : Filter.EnhancedDiamondPixelation.Value
    }

    interface EnhancedPixelation : VideoFilter<EnhancedPixelation.Value> {
        interface Value : Filter.EnhancedPixelation.Value
    }

    interface EnhancedZoomBlur : VideoFilter<EnhancedZoomBlur.Value> {
        interface Value : Filter.EnhancedZoomBlur.Value
    }

    interface EquirectangularProjection : VideoFilter<EquirectangularProjection.Value> {
        interface Value : Filter.ParameterValue {
            val fov: Int
            val angle: Int
        }
    }

    interface Erode : VideoFilter<Erode.Value> {
        interface Value : Filter.Erode.Value
    }

    interface Exposure : VideoFilter<Exposure.Value> {
        interface Value : Filter.Exposure.Value
    }

    interface FadedPrint : VideoFilter<FadedPrint.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val warmth: Int
        }
    }

    interface FallColors : VideoFilter<FallColors.Value> {
        interface Value : Filter.FallColors.Value
    }

    interface FalseColor : VideoFilter<FalseColor.Value> {
        interface Value : Filter.FalseColor.Value
    }

    interface FantasyLandscape : VideoFilter<FantasyLandscape.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Feedback : VideoFilter<Feedback.Value> {
        interface Value : Filter.Feedback.Value
    }

    interface FilmBurn : VideoFilter<FilmBurn.Value> {
        interface Value : Filter.ParameterValue {
            val intensity: Int
            val width: Int
        }
    }

    interface FilmGrain : VideoFilter<FilmGrain.Value> {
        interface Value : Filter.FilmGrain.Value
    }

    interface FilmHalation : VideoFilter<FilmHalation.Value> {
        interface Value : Filter.FilmHalation.Value
    }

    interface FilmNegative : VideoFilter<FilmNegative.Value> {
        interface Value : Filter.FilmNegative.Value
    }

    interface FilmPerforation : VideoFilter<FilmPerforation.Value> {
        interface Value : Filter.ParameterValue {
            val width: Int
            val count: Int
        }
    }

    interface FilmScratches : VideoFilter<FilmScratches.Value> {
        interface Value : Filter.ParameterValue {
            val opacity: Int
            val density: Int
        }
    }

    interface FilmStock50 : VideoFilter<FilmStock50.Value> {
        interface Value : Filter.FilmStock50.Value
    }

    interface Fireworks : VideoFilter<Fireworks.Value> {
        interface Value : Filter.Fireworks.Value
    }

    interface FishEye : VideoFilter<FishEye.Value> {
        interface Value : Filter.ParameterValue {
            val radius: Int
            val amplitude: Int
        }
    }

    interface FoggyNight : VideoFilter<FoggyNight.Value> {
        interface Value : Filter.FoggyNight.Value
    }

    interface FractalGlass : VideoFilter<FractalGlass.Value> {
        interface Value : Filter.FractalGlass.Value
    }

    interface FuturisticGradient : VideoFilter<FuturisticGradient.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Gallium : VideoFilter<Gallium.Value> {
        interface Value : Filter.Gallium.Value
    }

    interface Gamma : VideoFilter<Gamma.Value> {
        interface Value : Filter.Gamma.Value
    }

    interface GateWeave : VideoFilter<GateWeave.Value> {
        interface Value : Filter.ParameterValue {
            val amplitude: Int
            val frequency: Int
        }
    }

    interface GaussianBlur : VideoFilter<GaussianBlur.Value> {
        interface Value : Filter.GaussianBlur.Value
    }

    interface GlassHexTiles : VideoFilter<GlassHexTiles.Value> {
        interface Value : Filter.GlassHexTiles.Value
    }

    interface GlassRectTiles : VideoFilter<GlassRectTiles.Value> {
        interface Value : Filter.GlassRectTiles.Value
    }

    interface GlassSphere : VideoFilter<GlassSphere.Value> {
        interface Value : Filter.GlassSphereRefraction.Value
    }

    interface GlassTriangleTiles : VideoFilter<GlassTriangleTiles.Value> {
        interface Value : Filter.GlassTriangleTiles.Value
    }

    interface Glitch : VideoFilter<Glitch.Value> {
        interface Value : Filter.Glitch.Value
    }

    interface Glow : VideoFilter<Glow.Value> {
        interface Value : Filter.Glow.Value
    }

    interface GoldenForest : VideoFilter<GoldenForest.Value> {
        interface Value : Filter.GoldenForest.Value
    }

    interface GoldenHour : VideoFilter<GoldenHour.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface GradientMap : VideoFilter<GradientMap.Value> {
        interface Value : Filter.GradientMap.Value
    }

    interface GraphicNovel : VideoFilter<GraphicNovel.Value> {
        interface Value : Filter.ParameterValue {
            val edgeThickness: Int
            val posterization: Int
        }
    }

    interface Grayscale : VideoFilter<Grayscale.Value> {
        interface Value : Filter.Grayscale.Value
    }

    interface GreenSun : VideoFilter<GreenSun.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Greenish : VideoFilter<Greenish.Value> {
        interface Value : Filter.Greenish.Value
    }

    interface GridSineDistortion2 : VideoFilter<GridSineDistortion2.Value> {
        interface Value : Filter.GridSineDistortion2.Value
    }

    interface GuidedSmoothing : VideoFilter<GuidedSmoothing.Value> {
        interface Value : Filter.GuidedSmoothing.Value
    }

    interface HableFilmicToneMapping : VideoFilter<HableFilmicToneMapping.Value> {
        interface Value : Filter.HableFilmicToneMapping.Value
    }

    interface Halftone : VideoFilter<Halftone.Value> {
        interface Value : Filter.Halftone.Value
    }

    interface Haze : VideoFilter<Haze.Value> {
        interface Value : Filter.Haze.Value
    }

    interface HejlBurgessToneMapping : VideoFilter<HejlBurgessToneMapping.Value> {
        interface Value : Filter.HejlBurgessToneMapping.Value
    }

    interface HelixWaves : VideoFilter<HelixWaves.Value> {
        interface Value : Filter.HelixWaves.Value
    }

    interface HexKaleidoscope : VideoFilter<HexKaleidoscope.Value> {
        interface Value : Filter.HexKaleidoscope.Value
    }

    interface HexagonalDotDithering : VideoFilter<HexagonalDotDithering.Value> {
        interface Value : Filter.HexagonalDotDithering.Value
    }

    interface HighPass : VideoFilter<HighPass.Value> {
        interface Value : Filter.HighPass.Value
    }

    interface HighlightsShadows : VideoFilter<HighlightsShadows.Value> {
        interface Value : Filter.HighlightsAndShadows.Value
    }

    interface HopePoster : VideoFilter<HopePoster.Value> {
        interface Value : Filter.ParameterValue {
            val gamma: Int
            val smoothness: Int
        }
    }

    interface HorizontalLinesDithering : VideoFilter<HorizontalLinesDithering.Value> {
        interface Value : Filter.HorizontalLinesDithering.Value
    }

    interface Hot : VideoFilter<Hot.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface HotSummer : VideoFilter<HotSummer.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Hsv : VideoFilter<Hsv.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Hue : VideoFilter<Hue.Value> {
        interface Value : Filter.Hue.Value
    }

    interface HueShiftBands : VideoFilter<HueShiftBands.Value> {
        interface Value : Filter.HueShiftBands.Value
    }

    interface HueShiftFan : VideoFilter<HueShiftFan.Value> {
        interface Value : Filter.HueShiftFan.Value
    }

    interface HueShiftTunnel : VideoFilter<HueShiftTunnel.Value> {
        interface Value : Filter.HueShiftTunnel.Value
    }

    interface Inferno : VideoFilter<Inferno.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface InfraredFilm : VideoFilter<InfraredFilm.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val brightness: Int
        }
    }

    interface InkWash : VideoFilter<InkWash.Value> {
        interface Value : Filter.ParameterValue {
            val localNormalizationSize: Int
            val edgeProtection: Int
        }
    }

    interface InlineBreaks : VideoFilter<InlineBreaks.Value> {
        interface Value : Filter.InlineBreaks.Value
    }

    interface InterleavedGradientNoiseDithering :
        VideoFilter<InterleavedGradientNoiseDithering.Value> {
        interface Value : Filter.InterleavedGradientNoiseDithering.Value
    }

    interface InversionFractal : VideoFilter<InversionFractal.Value> {
        interface Value : Filter.InversionFractal.Value
    }

    interface IrisMask : VideoFilter<IrisMask.Value> {
        interface Value : Filter.ParameterValue {
            val radius: Int
            val softness: Int
        }
    }

    interface Isophotes : VideoFilter<Isophotes.Value> {
        interface Value : Filter.ParameterValue {
            val levels: Int
            val smoothness: Int
        }
    }

    interface JavaLookAndFeel : VideoFilter<JavaLookAndFeel.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Jet : VideoFilter<Jet.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Kaleidoscope : VideoFilter<Kaleidoscope.Value> {
        interface Value : Filter.Kaleidoscope.Value
    }

    interface Kodak : VideoFilter<Kodak.Value> {
        interface Value : Filter.Kodak.Value
    }

    interface Kuwahara : VideoFilter<Kuwahara.Value> {
        interface Value : Filter.Kuwahara.Value
    }

    interface LUT512x512 : VideoFilter<LUT512x512.Value> {
        interface Value : Filter.LUT512x512.Value
    }

    interface Laplacian : VideoFilter<Laplacian.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface LaplacianSimple : VideoFilter<LaplacianSimple.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface LavenderDream : VideoFilter<LavenderDream.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface LemonadeLight : VideoFilter<LemonadeLight.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface LensBlur : VideoFilter<LensBlur.Value> {
        interface Value : Filter.LensBlur.Value
    }

    interface LensGhosts : VideoFilter<LensGhosts.Value> {
        interface Value : Filter.ParameterValue {
            val intensity: Int
            val threshold: Int
        }
    }

    interface LenticularPrint : VideoFilter<LenticularPrint.Value> {
        interface Value : Filter.LenticularPrint.Value
    }

    interface Levels : VideoFilter<Levels.Value> {
        interface Value : Filter.Levels.Value
    }

    interface LinearBoxBlur : VideoFilter<LinearBoxBlur.Value> {
        interface Value : Filter.LinearBoxBlur.Value
    }

    interface LinearGaussianBlur : VideoFilter<LinearGaussianBlur.Value> {
        interface Value : Filter.LinearGaussianBlur.Value
    }

    interface LinearStackBlur : VideoFilter<LinearStackBlur.Value> {
        interface Value : Filter.LinearStackBlur.Value
    }

    interface LinearTiltShift : VideoFilter<LinearTiltShift.Value> {
        interface Value : Filter.LinearTiltShift.Value
    }

    interface LocalBinaryPattern : VideoFilter<LocalBinaryPattern.Value> {
        interface Value : Filter.LocalBinaryPattern.Value
    }

    interface LocalEntropyMap : VideoFilter<LocalEntropyMap.Value> {
        interface Value : Filter.LocalEntropyMap.Value
    }

    interface LocalOrientation : VideoFilter<LocalOrientation.Value> {
        interface Value : Filter.ParameterValue {
            val smoothness: Int
            val minimumThreshold: Int
        }
    }

    interface LogarithmicSpiral : VideoFilter<LogarithmicSpiral.Value> {
        interface Value : Filter.LogarithmicSpiral.Value
    }

    interface LogarithmicToneMapping : VideoFilter<LogarithmicToneMapping.Value> {
        interface Value : Filter.LogarithmicToneMapping.Value
    }

    interface LuminanceGradient : VideoFilter<LuminanceGradient.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface LuminanceGradientMap : VideoFilter<LuminanceGradientMap.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Magma : VideoFilter<Magma.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface MedianBlur : VideoFilter<MedianBlur.Value> {
        interface Value : Filter.MedianBlur.Value
    }

    interface MicroMacroPixelation : VideoFilter<MicroMacroPixelation.Value> {
        interface Value : Filter.MicroMacroPixelation.Value
    }

    interface Mirror : VideoFilter<Mirror.Value> {
        interface Value : Filter.Mirror.Value
    }

    interface MissEtikate : VideoFilter<MissEtikate.Value> {
        interface Value : Filter.MissEtikate.Value
    }

    interface Monochrome : VideoFilter<Monochrome.Value> {
        interface Value : Filter.Monochrome.Value
    }

    interface MorphologicalGradient : VideoFilter<MorphologicalGradient.Value> {
        interface Value : Filter.MorphologicalGradient.Value
    }

    interface MotionBlur : VideoFilter<MotionBlur.Value> {
        interface Value : Filter.MotionBlur.Value
    }

    interface MotionContour : VideoFilter<MotionContour.Value> {
        interface Value : Filter.ParameterValue {
            val intensity: Int
            val sensitivity: Int
        }
    }

    interface MotionDifference : VideoFilter<MotionDifference.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface MotionHeatmap : VideoFilter<MotionHeatmap.Value> {
        interface Value : Filter.ParameterValue {
            val sensitivity: Int
            val trailMs: Int
            val opacity: Int
            val palette: GradientPalette
        }
    }

    interface MotionSmear : VideoFilter<MotionSmear.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val distance: Int
        }
    }

    interface MotionTrails : VideoFilter<MotionTrails.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface NadirZenith : VideoFilter<NadirZenith.Value> {
        interface Value : Filter.ParameterValue {
            val mode: Int
        }
    }

    interface NativeStackBlur : VideoFilter<NativeStackBlur.Value> {
        interface Value : Filter.NativeStackBlur.Value
    }

    interface Negative : VideoFilter<Negative.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface NightMagic : VideoFilter<NightMagic.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface NightVision : VideoFilter<NightVision.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface NonLocalMeans : VideoFilter<NonLocalMeans.Value> {
        interface Value : Filter.NonLocalMeans.Value
    }

    interface NonMaximumSuppression : VideoFilter<NonMaximumSuppression.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface NucleusPixelation : VideoFilter<NucleusPixelation.Value> {
        interface Value : Filter.NucleusPixelation.Value
    }

    interface Ocean : VideoFilter<Ocean.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Offset : VideoFilter<Offset.Value> {
        interface Value : Filter.Offset.Value
    }

    interface Oil : VideoFilter<Oil.Value> {
        interface Value : Filter.Oil.Value
    }

    interface Opening : VideoFilter<Opening.Value> {
        interface Value : Filter.Opening.Value
    }

    interface OrangeHaze : VideoFilter<OrangeHaze.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface OrbitalPixelation : VideoFilter<OrbitalPixelation.Value> {
        interface Value : Filter.OrbitalPixelation.Value
    }

    interface Parula : VideoFilter<Parula.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Pastel : VideoFilter<Pastel.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface PencilPortrait : VideoFilter<PencilPortrait.Value> {
        interface Value : Filter.ParameterValue {
            val strokeLength: Int
            val angle: Int
        }
    }

    interface PhotoelasticStress : VideoFilter<PhotoelasticStress.Value> {
        interface Value : Filter.PhotoelasticStress.Value
    }

    interface Pinch : VideoFilter<Pinch.Value> {
        interface Value : Filter.Pinch.Value
    }

    interface Pink : VideoFilter<Pink.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface PinkDream : VideoFilter<PinkDream.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface PixelMelt : VideoFilter<PixelMelt.Value> {
        interface Value : Filter.PixelMelt.Value
    }

    interface Pixelation : VideoFilter<Pixelation.Value> {
        interface Value : Filter.Pixelation.Value
    }

    interface Plasma : VideoFilter<Plasma.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface PoissonBlur : VideoFilter<PoissonBlur.Value> {
        interface Value : Filter.PoissonBlur.Value
    }

    interface PolarCoordinates : VideoFilter<PolarCoordinates.Value> {
        interface Value : Filter.PolarCoordinates.Value
    }

    interface Polaroid : VideoFilter<Polaroid.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface PosterEdges : VideoFilter<PosterEdges.Value> {
        interface Value : Filter.ParameterValue {
            val threshold: Int
            val levels: Int
        }
    }

    interface Posterize : VideoFilter<Posterize.Value> {
        interface Value : Filter.Posterize.Value
    }

    interface PosterizedDithering : VideoFilter<PosterizedDithering.Value> {
        interface Value : Filter.ParameterValue {
            val colorLevels: Int
            val intensity: Int
        }
    }

    interface ProgressiveScaling : VideoFilter<ProgressiveScaling.Value> {
        interface Value : Filter.ProgressiveScaling.Value
    }

    interface Protanopia : VideoFilter<Protanopia.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Protonomaly : VideoFilter<Protonomaly.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface PulseGridPixelation : VideoFilter<PulseGridPixelation.Value> {
        interface Value : Filter.PulseGridPixelation.Value
    }

    interface PurpleMist : VideoFilter<PurpleMist.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Quicksilver : VideoFilter<Quicksilver.Value> {
        interface Value : Filter.Quicksilver.Value
    }

    interface RGB : VideoFilter<RGB.Value> {
        interface Value : Filter.RGB.Value
    }

    interface RadialInterpolate : VideoFilter<RadialInterpolate.Value> {
        interface Value : Filter.RadialInterpolate.Value
    }

    interface RadialShimmer : VideoFilter<RadialShimmer.Value> {
        interface Value : Filter.RadialShimmer.Value
    }

    interface RadialStreak : VideoFilter<RadialStreak.Value> {
        interface Value : Filter.RadialStreak.Value
    }

    interface RadialWeavePixelation : VideoFilter<RadialWeavePixelation.Value> {
        interface Value : Filter.RadialWeavePixelation.Value
    }

    interface Rainbow : VideoFilter<Rainbow.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface RainbowWorld : VideoFilter<RainbowWorld.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface RandomColorDispersion : VideoFilter<RandomColorDispersion.Value> {
        interface Value : Filter.RandomColorDispersion.Value
    }

    interface RandomDithering : VideoFilter<RandomDithering.Value> {
        interface Value : Filter.RandomDithering.Value
    }

    interface RandomKaleidoscopeGrid : VideoFilter<RandomKaleidoscopeGrid.Value> {
        interface Value : Filter.RandomKaleidoscopeGrid.Value
    }

    interface RedSwirl : VideoFilter<RedSwirl.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface ReduceNoise : VideoFilter<ReduceNoise.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Refraction : VideoFilter<Refraction.Value> {
        interface Value : Filter.SphereRefraction.Value
    }

    interface ReplaceColor : VideoFilter<ReplaceColor.Value> {
        interface Value : Filter.ReplaceColor.Value
    }

    interface RetroYellow : VideoFilter<RetroYellow.Value> {
        interface Value : Filter.RetroYellow.Value
    }

    interface RingBlur : VideoFilter<RingBlur.Value> {
        interface Value : Filter.RingBlur.Value
    }

    interface Ripple : VideoFilter<Ripple.Value> {
        interface Value : Filter.Ripple.Value
    }

    interface Risograph : VideoFilter<Risograph.Value> {
        interface Value : Filter.Risograph.Value
    }

    interface RollingShutter : VideoFilter<RollingShutter.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val angle: Int
        }
    }

    interface RubberStamp : VideoFilter<RubberStamp.Value> {
        interface Value : Filter.RubberStamp.Value
    }

    interface Rubidium : VideoFilter<Rubidium.Value> {
        interface Value : Filter.Rubidium.Value
    }

    interface Saturation : VideoFilter<Saturation.Value> {
        interface Value : Filter.Saturation.Value
    }

    interface Scanlines : VideoFilter<Scanlines.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
            val spacing: Int
        }
    }

    interface Sepia : VideoFilter<Sepia.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface ShadowTrails : VideoFilter<ShadowTrails.Value> {
        interface Value : Filter.ParameterValue {
            val trailPersistence: Int
            val threshold: Int
        }
    }

    interface Sharpen : VideoFilter<Sharpen.Value> {
        interface Value : Filter.Sharpen.Value
    }

    interface Shear : VideoFilter<Shear.Value> {
        interface Value : Filter.Shear.Value
    }

    interface ShockSharpening : VideoFilter<ShockSharpening.Value> {
        interface Value : Filter.ShockSharpening.Value
    }

    interface ShuffleBlur : VideoFilter<ShuffleBlur.Value> {
        interface Value : Filter.ShuffleBlur.Value
    }

    interface SilverScreen : VideoFilter<SilverScreen.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val balance: Int
        }
    }

    interface SimpleSketch : VideoFilter<SimpleSketch.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface SimpleSolarize : VideoFilter<SimpleSolarize.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface SimpleThresholdDithering : VideoFilter<SimpleThresholdDithering.Value> {
        interface Value : Filter.SimpleThresholdDithering.Value
    }

    interface SimpleWeavePixelation : VideoFilter<SimpleWeavePixelation.Value> {
        interface Value : Filter.SimpleWeavePixelation.Value
    }

    interface Sketch : VideoFilter<Sketch.Value> {
        interface Value : Filter.Sketch.Value
    }

    interface SlitScan : VideoFilter<SlitScan.Value> {
        interface Value : Filter.ParameterValue {
            val speed: Int
            val size: Int
        }
    }

    interface SmoothKaleidoscope : VideoFilter<SmoothKaleidoscope.Value> {
        interface Value : Filter.SmoothKaleidoscope.Value
    }

    interface Sobel : VideoFilter<Sobel.Value> {
        interface Value : Filter.SobelEdgeDetection.Value
    }

    interface SobelSimple : VideoFilter<SobelSimple.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface SobelThreshold : VideoFilter<SobelThreshold.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface SoftElegance : VideoFilter<SoftElegance.Value> {
        interface Value : Filter.SoftElegance.Value
    }

    interface SoftEleganceVariant : VideoFilter<SoftEleganceVariant.Value> {
        interface Value : Filter.SoftEleganceVariant.Value
    }

    interface SoftSpringLight : VideoFilter<SoftSpringLight.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Solarize : VideoFilter<Solarize.Value> {
        interface Value : Filter.Solarize.Value
    }

    interface SpacePortal : VideoFilter<SpacePortal.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface SpectralFire : VideoFilter<SpectralFire.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface SpecularHighlightSuppression : VideoFilter<SpecularHighlightSuppression.Value> {
        interface Value : Filter.SpecularHighlightSuppression.Value
    }

    interface SphereLensDistortion : VideoFilter<SphereLensDistortion.Value> {
        interface Value : Filter.SphereLensDistortion.Value
    }

    interface SpinFeedback : VideoFilter<SpinFeedback.Value> {
        interface Value : Filter.ParameterValue {
            val trailPersistence: Int
            val angle: Int
        }
    }

    interface SpiralArms : VideoFilter<SpiralArms.Value> {
        interface Value : Filter.SpiralArms.Value
    }

    interface SpiralBreaks : VideoFilter<SpiralBreaks.Value> {
        interface Value : Filter.SpiralBreaks.Value
    }

    interface SpiralDroste : VideoFilter<SpiralDroste.Value> {
        interface Value : Filter.SpiralDroste.Value
    }

    interface SpiralHalftoneDithering : VideoFilter<SpiralHalftoneDithering.Value> {
        interface Value : Filter.SpiralHalftoneDithering.Value
    }

    interface SplitDiopter : VideoFilter<SplitDiopter.Value> {
        interface Value : Filter.ParameterValue {
            val blurRadius: Int
            val position: Int
        }
    }

    interface Spring : VideoFilter<Spring.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface SquareFresnel : VideoFilter<SquareFresnel.Value> {
        interface Value : Filter.SquareFresnel.Value
    }

    interface SquareSpiralDroste : VideoFilter<SquareSpiralDroste.Value> {
        interface Value : Filter.SquareSpiralDroste.Value
    }

    interface SquareToCircle : VideoFilter<SquareToCircle.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val zoom: Int
        }
    }

    interface StaggeredPixelation : VideoFilter<StaggeredPixelation.Value> {
        interface Value : Filter.StaggeredPixelation.Value
    }

    interface StarBlur : VideoFilter<StarBlur.Value> {
        interface Value : Filter.StarBlur.Value
    }

    interface StereographicProjection : VideoFilter<StereographicProjection.Value> {
        interface Value : Filter.ParameterValue {
            val radius: Int
            val angle: Int
        }
    }

    interface StreakCircles : VideoFilter<StreakCircles.Value> {
        interface Value : Filter.StreakCircles.Value
    }

    interface StreakExpand : VideoFilter<StreakExpand.Value> {
        interface Value : Filter.StreakExpand.Value
    }

    interface Strobe : VideoFilter<Strobe.Value> {
        interface Value : Filter.ParameterValue {
            val fps: Int
        }
    }

    interface Summer : VideoFilter<Summer.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Sunrise : VideoFilter<Sunrise.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Swirl : VideoFilter<Swirl.Value> {
        interface Value : Filter.SwirlDistortion.Value
    }

    interface TealOrange : VideoFilter<TealOrange.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface TemporalDenoise : VideoFilter<TemporalDenoise.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
            val sensitivity: Int
        }
    }

    interface Threshold : VideoFilter<Threshold.Value> {
        interface Value : Filter.Threshold.Value
    }

    interface TiledStreak : VideoFilter<TiledStreak.Value> {
        interface Value : Filter.TiledStreak.Value
    }

    interface TiltShift : VideoFilter<TiltShift.Value> {
        interface Value : Filter.RadialTiltShift.Value
    }

    interface ToneCurves : VideoFilter<ToneCurves.Value> {
        interface Value : Filter.ToneCurves.Value
    }

    interface Toon : VideoFilter<Toon.Value> {
        interface Value : Filter.Toon.Value
    }

    interface TopHat : VideoFilter<TopHat.Value> {
        interface Value : Filter.TopHat.Value
    }

    interface TriTone : VideoFilter<TriTone.Value> {
        interface Value : Filter.TriTone.Value
    }

    interface Tritanopia : VideoFilter<Tritanopia.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Tritonomaly : VideoFilter<Tritonomaly.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Tunnel : VideoFilter<Tunnel.Value> {
        interface Value : Filter.ParameterValue {
            val depth: Int
            val angle: Int
        }
    }

    interface Turbo : VideoFilter<Turbo.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Twilight : VideoFilter<Twilight.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface TwilightShifted : VideoFilter<TwilightShifted.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Twirl : VideoFilter<Twirl.Value> {
        interface Value : Filter.Twirl.Value
    }

    interface TwoStrip : VideoFilter<TwoStrip.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
            val balance: Int
        }
    }

    interface Uchimura : VideoFilter<Uchimura.Value> {
        interface Value : Filter.Uchimura.Value
    }

    interface UnderwaterRestoration : VideoFilter<UnderwaterRestoration.Value> {
        interface Value : Filter.UnderwaterRestoration.Value
    }

    interface Unsharp : VideoFilter<Unsharp.Value> {
        interface Value : Filter.Unsharp.Value
    }

    interface VerticalLinesDithering : VideoFilter<VerticalLinesDithering.Value> {
        interface Value : Filter.VerticalLinesDithering.Value
    }

    interface Vhs : VideoFilter<Vhs.Value> {
        interface Value : Filter.VHS.Value
    }

    interface Vibrance : VideoFilter<Vibrance.Value> {
        interface Value : Filter.Vibrance.Value
    }

    interface Vignette : VideoFilter<Vignette.Value> {
        interface Value : Filter.Vignette.Value
    }

    interface Vintage : VideoFilter<Vintage.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface Viridis : VideoFilter<Viridis.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface VortexPixelation : VideoFilter<VortexPixelation.Value> {
        interface Value : Filter.VortexPixelation.Value
    }

    interface Warm : VideoFilter<Warm.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Float
        }
    }

    interface WarpByIntensity : VideoFilter<WarpByIntensity.Value> {
        interface Value : Filter.ParameterValue {
            val horizontal: Int
            val vertical: Int
        }
    }

    interface WaterDrop : VideoFilter<WaterDrop.Value> {
        interface Value : Filter.WaterDrop.Value
    }

    interface WaterReflection : VideoFilter<WaterReflection.Value> {
        interface Value : Filter.ParameterValue {
            val height: Int
            val amplitude: Int
        }
    }

    interface WaveLinesDithering : VideoFilter<WaveLinesDithering.Value> {
        interface Value : Filter.WaveLinesDithering.Value
    }

    interface WaveletDenoise : VideoFilter<WaveletDenoise.Value> {
        interface Value : Filter.WaveletDenoise.Value
    }

    interface Waves : VideoFilter<Waves.Value> {
        interface Value : Filter.ParameterValue {
            val amplitude: Int
            val frequency: Int
        }
    }

    interface WeakPixelInclusion : VideoFilter<WeakPixelInclusion.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface WhiteBalance : VideoFilter<WhiteBalance.Value> {
        interface Value : Filter.WhiteBalance.Value
    }

    interface Winter : VideoFilter<Winter.Value> {
        interface Value : Filter.ParameterValue {
            val strength: Int
        }
    }

    interface Xdog : VideoFilter<Xdog.Value> {
        interface Value : Filter.Xdog.Value
    }

    interface ZoomBlur : VideoFilter<ZoomBlur.Value> {
        interface Value : Filter.ZoomBlur.Value
    }

    interface ZoomFeedback : VideoFilter<ZoomFeedback.Value> {
        interface Value : Filter.ParameterValue {
            val trailPersistence: Int
            val zoom: Int
        }
    }
}