# Amazon Alexa — voice entry and companion controls

**Evidence:** official app listing https://play.google.com/store/apps/details?id=com.amazon.dee.app&hl=en. The publisher positions Alexa as a voice assistant with app-based device and smart-home controls. The pictured app is not evidence that Alexa+ or any particular third-party action is available on the user’s account, region or device.

**Images:** `img/alexa/play_0.png` is publisher Play Store promotional artwork headed “Talk to Alexa on-the-go.” The light phone interface shows a greeting, suggestion chips and a Devices area. `play_4.png` shows a Devices page with grouped room cards and a device list including a light with an On state. Although hosted on an Android listing, the phone artwork has iPhone-style hardware chrome: do not treat it as a verified Android screenshot or infer Android parity.

**Adopt:** represent the device, current state and next action explicitly; support a spoken confirmation after a state callback. **Avoid:** claiming an action worked merely because a command was sent; permissions and connected devices differ. **Synthetic test:** “Turn on the lamp” → only after a reliable device response, say “The lamp is on” and show a state card.
