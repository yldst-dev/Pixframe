package com.yldst.pixframe.platform

import com.yldst.pixframe.data.HapticsController
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

class IosHaptics : HapticsController {
    override var enabled: Boolean = true

    private val selection = UISelectionFeedbackGenerator()
    private val light = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val medium = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val soft = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleSoft)
    private val rigid = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid)
    private val heavy = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private val notification = UINotificationFeedbackGenerator()

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (!enabled) return
        dispatch_async(dispatch_get_main_queue()) { block() }
    }

    override fun tick() = runOnMain {
        selection.prepare()
        selection.selectionChanged()
    }

    override fun click() = runOnMain {
        light.prepare()
        light.impactOccurred()
    }

    override fun expand() = runOnMain {
        medium.prepare()
        medium.impactOccurred()
    }

    override fun collapse() = runOnMain {
        soft.prepare()
        soft.impactOccurred()
    }

    override fun confirm() = runOnMain {
        notification.prepare()
        notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
    }

    override fun error() = runOnMain {
        notification.prepare()
        notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeError)
    }

    override fun delete() = runOnMain {
        heavy.prepare()
        heavy.impactOccurred()
    }

    override fun boundary() = runOnMain {
        rigid.prepare()
        rigid.impactOccurred()
    }
}
