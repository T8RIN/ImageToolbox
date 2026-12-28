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

package com.t8rin.imagetoolbox.core.data.di

import android.content.Context
import android.os.Build
import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.network.DeDupeConcurrentRequestStrategy
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.allowHardware
import coil3.request.maxBitmapSize
import coil3.size.Size
import coil3.util.Logger
import coil3.video.VideoFrameDecoder
import com.gemalto.jp2.coil.Jpeg2000Decoder
import com.t8rin.awebp.coil.AnimatedWebPDecoder
import com.t8rin.djvu_coder.coil.DjvuDecoder
import com.t8rin.imagetoolbox.core.data.coil.AnimatedJxlDecoder
import com.t8rin.imagetoolbox.core.data.coil.AnimatedPngDecoderFactory
import com.t8rin.imagetoolbox.core.data.coil.Base64Fetcher
import com.t8rin.imagetoolbox.core.data.coil.CoilLogger
import com.t8rin.imagetoolbox.core.data.coil.HeifDecoder
import com.t8rin.imagetoolbox.core.data.coil.ImageToolboxDecoder
import com.t8rin.imagetoolbox.core.data.coil.OpenCvDecoder
import com.t8rin.imagetoolbox.core.data.coil.OpenRasterDecoder
import com.t8rin.imagetoolbox.core.data.coil.OriginalUriMapper
import com.t8rin.imagetoolbox.core.data.coil.PdfDecoder
import com.t8rin.imagetoolbox.core.data.coil.QoiDecoder
import com.t8rin.imagetoolbox.core.data.coil.SvgDecoderCompat
import com.t8rin.imagetoolbox.core.data.coil.SvgFetcher
import com.t8rin.imagetoolbox.core.data.coil.TimeMeasureInterceptor
import com.t8rin.imagetoolbox.core.data.coil.VVCDecoder
import com.t8rin.imagetoolbox.core.data.coil.rawDecodeOptions
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.resources.BuildConfig
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.psd.coil.PsdDecoder
import com.t8rin.raw_coder.coil.RawDecoder
import com.t8rin.tiff_coder.coil.TiffDecoder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import java.io.File
import javax.inject.Singleton

@OptIn(DelicateCoilApi::class, ExperimentalCoilApi::class)
@Module
@InstallIn(SingletonComponent::class)
internal object ImageLoaderModule {

    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext context: Context,
        logger: Logger?,
        componentRegistry: ComponentRegistry,
        dispatchersHolder: DispatchersHolder
    ): ImageLoader = context.imageLoader.newBuilder()
        .components(componentRegistry)
        .coroutineContext(dispatchersHolder.defaultDispatcher)
        .decoderCoroutineContext(dispatchersHolder.decodingDispatcher)
        .fetcherCoroutineContext(dispatchersHolder.ioDispatcher)
        .allowHardware(false)
        .maxBitmapSize(Size.ORIGINAL)
        .diskCache {
            DiskCache.Builder()
                .directory(File(context.cacheDir, "coil").apply(File::mkdirs))
                .maxSizePercent(0.2)
                .cleanupCoroutineContext(dispatchersHolder.ioDispatcher)
                .build()
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, 0.3)
                .build()
        }
        .logger(logger)
        .build()
        .also(SingletonImageLoader::setUnsafe)

    @Provides
    @Singleton
    fun provideCoilLogger(): Logger = CoilLogger()

    @Provides
    @Singleton
    fun provideComponentRegistry(
        client: HttpClient,
        settingsProvider: SettingsProvider
    ): ComponentRegistry = ComponentRegistry.Builder()
        .apply {
            add(OriginalUriMapper)
            add(
                KtorNetworkFetcherFactory(
                    httpClient = client,
                    concurrentRequestStrategy = DeDupeConcurrentRequestStrategy()
                )
            )
            add(VideoFrameDecoder.Factory())
            add(OpenCvDecoder.Factory())
            add(
                RawDecoder.Factory {
                    settingsProvider.settingsState.value.rawDecodeOptions()
                }
            )
            add(TiffDecoder.Factory())
            add(AnimatedPngDecoderFactory)
            if (Build.VERSION.SDK_INT >= 28) add(AnimatedImageDecoder.Factory())
            else {
                add(GifDecoder.Factory())
                add(AnimatedWebPDecoder.Factory())
            }
            add(SvgFetcher.mapper)
            add(SvgFetcher)
            add(SvgDecoderCompat.Factory())
            add(VVCDecoder.Factory())
            add(HeifDecoder.Factory())
            add(AnimatedJxlDecoder.Factory())
            add(Jpeg2000Decoder.Factory())
            add(QoiDecoder.Factory())
            add(PsdDecoder.Factory())
            add(ImageToolboxDecoder.Factory())
            add(OpenRasterDecoder.Factory())
            add(DjvuDecoder.Factory())
            add(Base64Fetcher.Factory())
            add(PdfDecoder.Factory())
            if (BuildConfig.DEBUG) add(TimeMeasureInterceptor)
        }
        .build()

}
