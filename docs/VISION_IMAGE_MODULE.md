# Jarvis Vision & Image Module

## Current implementation

The dashboard includes a user-initiated photo picker based on Android's Storage Access Framework (GetContent). Jarvis receives only the image selected by the user; it does not request broad gallery access.

The selected image is decoded off the main thread and downsampled so its largest dimension is no more than 2048 pixels before OCR and image labeling. The downsampling calculation accounts for odd image dimensions. Bitmap copies and local model preprocessing also run away from the UI thread. This reduces memory pressure and UI stalls on entry-level Android devices.

The dashboard also includes an offline Simple Drawing Studio. It creates small, white-background vector sketches using local templates (counterculture, peace, environment, science, school, and a generic fallback), previews the result, and saves it to Pictures/OpenJarvis through MediaStore. It uses no network, API key, subscription, or per-image service charge. This is a template renderer, not a free-form generative image model; arbitrary subjects map to the generic template until more templates are added.

Text recognition uses the bundled ML Kit Latin text-recognition model through VisionModule. Basic image labeling uses ML Kit's bundled image-labeling model (approximately 5.7 MB added to the app). Both run on-device without requiring a cloud inference API. The selected image is not uploaded to a remote provider by these features.

## On-device generative image understanding evaluation

The official ML Kit GenAI Image Description API uses Gemini Nano through Android AICore and can produce a short image description. It is not a general-purpose, free-form visual question-answering API. The documented language support is currently English, and availability must be checked at runtime with `checkFeatureStatus()`.

The official supported-device list does not currently include the HONOR X6C. The X6C's Helio G81 Ultra and Android 15 specifications do not establish Gemini Nano/AICore compatibility. Therefore, Jarvis must not add this API as a required dependency or present it as available on the target phone. Revisit only if Google adds the exact device or runtime checks on the physical X6C confirm support. If added later, treat it as an optional capability and retain the current local OCR/labels when unavailable.

References:
- [ML Kit GenAI overview and supported devices](https://developers.google.com/ml-kit/genai)
- [ML Kit GenAI Image Description API](https://developers.google.cn/ml-kit/genai/image-description/android?hl=en)
- [HONOR X6c official specifications](https://www.honor.com/latam/phones/honor-x6c/spec/)

## Current limits

- The module extracts visible text and returns up to five general image labels from ML Kit's on-device image-labeling model.
- Labels are broad predictions (for example, common objects or scene categories), not a detailed explanation or guaranteed identification.
- It does not yet answer free-form questions about objects, scenes, diagrams, or people in a photo.
- The new local sketch feature creates only a fixed set of simple template drawings; it does not yet generate arbitrary images with an AI model or edit uploaded photos.
- The current OCR recognizer is configured for Latin script. Other scripts require additional recognizer support and testing.
- OCR quality depends on focus, lighting, orientation, handwriting, and image resolution.

## Next milestones

1. Add camera capture using Android's camera APIs, without requesting unrelated permissions.
2. Add a settings control for separate cloud-image consent, then require that check before any selected image leaves the device.
3. Evaluate a genuinely on-device image-understanding model against HONOR X6C memory, storage, latency, and thermal limits.
4. Expand simple drawing templates based on real examples and add rendering/save tests; preserve the offline, no-paid-fallback behavior.
5. Add camera capture using CameraX if it can be implemented without unrelated permissions.
6. Add tests for image decoding bounds, cancellation, OCR/labeling failures, sketch prompt classification, and privacy boundaries. The power-of-two downsampling calculation and sketch topic classifier now have JVM unit tests.

## Cost and privacy policy

- Local photo selection and OCR must not require a paid API.
- Never upload a selected photo silently.
- Text/prompt sharing consent does not authorize sending image bytes. Cloud image analysis requires a separate, explicit opt-in for the currently selected provider.
- The adapter exposes a fail-closed image-consent check for future image requests. No cloud image-upload path is implemented or authorized by this change.
- The template-based sketch renderer is local and free to use, but its output is limited to its templates.
- Jarvis must not silently fall back to a paid image-generation service. If a future AI image provider is added, show the provider and cost/limit information and require explicit authorization.
