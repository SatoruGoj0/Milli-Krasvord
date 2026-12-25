import type { CapacitorConfig } from "@capacitor/cli";

const config: CapacitorConfig = {
  appId: "az.sozxana.app",
  appName: "SözXana",
  webDir: "out",
  android: {
    backgroundColor: "#FAF8F3",
    allowMixedContent: false,
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 900,
      backgroundColor: "#FAF8F3",
      showSpinner: false,
      androidSplashResourceName: "splash",
      androidScaleType: "CENTER_CROP",
    },
    StatusBar: {
      style: "LIGHT",
      backgroundColor: "#FAF8F3",
    },
  },
};

export default config;
