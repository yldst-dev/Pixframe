import { Capacitor } from '@capacitor/core';
import { SplashScreen } from '@capacitor/splash-screen';
import { CapacitorUpdater } from '@capgo/capacitor-updater';

async function finishNativeLaunch(): Promise<void> {
  if (!Capacitor.isNativePlatform()) return;

  void CapacitorUpdater.notifyAppReady();
  await SplashScreen.hide();
}

void finishNativeLaunch();
