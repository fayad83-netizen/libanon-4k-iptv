package com.libanon4k.tv

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

/** Application — يهيّئ Coil (شعارات القنوات / البوسترات) مع Cache */
class LibanonApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("coil")).maxSizePercent(0.05).build() }
        .crossfade(true)
        .build()
}
