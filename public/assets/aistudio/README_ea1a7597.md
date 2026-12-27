# Stress Reset

Stress Reset is a Flutter app with an interactive, procedural Three.js nature
environment. An on-device check-in score selects an initial scene:

- **High stress (7-10):** cool, misty riverside with gently flowing water.
- **Medium stress (4-6):** a soft-lit pine forest with drifting atmospheric dust.
- **Low stress (1-3):** a warm golden mountain valley.

Use the scene controls to switch between Riverside, Pine Forest, and Mountain.
The stress slider subtly adjusts water flow, wind, and ambient particles while
the landscape and lighting transition smoothly. The scenes use generated
geometry and instanced trees; no paid services, downloaded environment assets,
or AI calls are required. The check-in remains on-device and is a wellness
estimate, not a medical assessment.

## Mobile and offline integration

Android and iOS render `assets/3d_world.html` in `webview_flutter`. The HTML,
Three.js r128 runtime, and `DeviceOrientationControls` are bundled under
`assets/`; the mobile WebView inlines the bundled scripts into the local page,
so starting and using a session does not require network access. The existing
Flutter web target continues to use the HTML page and loads the same scripts
from Flutter's local asset URLs.

On supported phones, tap **ENABLE MOTION** to grant motion access and control
the view by turning the phone. iOS prompts for permission from that tap;
Android WebView uses the available device-orientation events. This provides
360-degree head-look for handheld use or a simple headset box; it does not
provide stereoscopic rendering or native WebXR headset tracking.

The renderer uses hardware-accelerated WebGL, disables antialiasing on touch
devices, caps mobile pixel ratio at 1.25, and reduces mobile particle count.
Android hardware acceleration is enabled in the activity manifest. Motion is
opt-in, so the scene remains usable with touch or mouse when sensors are not
available.

## Build and run

Install Flutter and the Android SDK, then from the project directory:

```powershell
flutter pub get
flutter run
```

To generate and install a debug APK:

```powershell
flutter build apk --debug
adb install -r build\app\outputs\flutter-apk\app-debug.apk
```

The APK is written to `build\app\outputs\flutter-apk\app-debug.apk`.
For iOS, use macOS with Xcode and run `flutter build ios --debug`; the same
bundled WebView scene and motion-permission flow are used.

To run the web version, use `flutter run -d chrome`. For web deployment,
publish `build/web` and serve Flutter's bundled
`assets/assets/3d_world.html` and `assets/assets/vendor/` files together.

The bundled Three.js files are distributed under the MIT license; see
`assets/vendor/THREE-LICENSE.txt`.

## Getting Started

- [Learn Flutter](https://docs.flutter.dev/)
- [Flutter web deployment](https://docs.flutter.dev/deployment/web)
