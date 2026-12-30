package com.yldst.pixframe.platform

import com.yldst.pixframe.data.UpdateCheckResult
import com.yldst.pixframe.data.UpdateClient
import com.yldst.pixframe.data.update.AppUpdateParser
import com.yldst.pixframe.data.update.UpdateInfo
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSBundle
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.UIKit.UIApplication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

class IosUpdateClient : UpdateClient {
    override val appVersionName: String
        get() = (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: "3.0.0"

    override suspend fun checkLatestRelease(): UpdateCheckResult {
        val url = NSURL.URLWithString(AppUpdateParser.LATEST_RELEASE_API) ?: return UpdateCheckResult.Failed
        val request = NSMutableURLRequest(
            uRL = url,
            cachePolicy = NSURLRequestReloadIgnoringLocalCacheData,
            timeoutInterval = 15.0,
        ).apply {
            setHTTPMethod("GET")
            setValue("application/vnd.github+json", forHTTPHeaderField = "Accept")
            setValue("Pixframe-iOS/$appVersionName", forHTTPHeaderField = "User-Agent")
        }

        val body = suspendCancellableCoroutine<String?> { cont ->
            val task = NSURLSession.sharedSession.dataTaskWithRequest(request) { data, response, error ->
                if (!cont.isActive) return@dataTaskWithRequest
                val http = response as? NSHTTPURLResponse
                if (error != null || data == null || http == null || http.statusCode !in 200..299) {
                    cont.resume(null)
                } else {
                    cont.resume(data.toByteArray().decodeToString())
                }
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        } ?: return UpdateCheckResult.Failed

        val parsed = AppUpdateParser.parseLatestRelease(body, appVersionName)
        return if (parsed != null) UpdateCheckResult.UpdateAvailable(parsed) else UpdateCheckResult.UpToDate
    }

    override fun openAltStoreOrRelease(info: UpdateInfo): Boolean {
        val altStoreUrl = NSURL.URLWithString("altstore://source?url=${info.altStoreSourceUrl}")
        val fallbackUrl = NSURL.URLWithString(info.releasePageUrl)
        if (altStoreUrl == null && fallbackUrl == null) return false
        dispatch_async(dispatch_get_main_queue()) {
            val app = UIApplication.sharedApplication
            if (altStoreUrl != null && app.canOpenURL(altStoreUrl)) {
                app.openURL(altStoreUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
            } else if (fallbackUrl != null && AppUpdateParser.isAllowedReleasePageUrl(info.releasePageUrl)) {
                app.openURL(fallbackUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
            }
        }
        return true
    }

    override fun openReleasePage(url: String): Boolean {
        if (!AppUpdateParser.isAllowedReleasePageUrl(url)) return false
        val target = NSURL.URLWithString(url) ?: return false
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.openURL(target, options = emptyMap<Any?, Any>(), completionHandler = null)
        }
        return true
    }
}
