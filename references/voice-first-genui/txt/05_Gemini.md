# Google Gemini — multimodal context and response-rich UI

**Evidence:** official Android app listing https://play.google.com/store/apps/details?id=com.google.android.apps.bard&hl=en and Google Research S26. Google describes an experimental generative UI distinct from static cards; availability, supported surfaces and account eligibility vary. Gemini Live and Google Research’s dynamic-view experiment must not be treated as identical features.

**Images:** `img/gemini/play_1.png` is Google Play promotional artwork depicting a camera view of a plant, a speech prompt overlay asking how often to water it, and circular controls at the bottom of the phone. `play_3.png` shows a dark chat response about aqueducts with a large illustrated, labeled visual and an Explore pill. The images demonstrate vendor-presented context and answer layouts, not proof of actual generation method or live performance.

**Adopt:** pair a spoken answer with the specific artifact the task benefits from, such as a labeled image or a compact event card. **Avoid:** assuming a screenshot shows autonomous actions, always-on camera access or full UI generation. **Synthetic test:** “How do I care for this plant?” → say uncertainty if identification is uncertain; support with a labeled plant card after the user deliberately shares the image.
