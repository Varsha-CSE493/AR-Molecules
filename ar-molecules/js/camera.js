/**
 * Manages WebRTC getUserMedia camera access for fallback AR overlay and capability checks.
 */
export class CameraController {
  constructor(videoElement) {
    this.videoElement = videoElement;
    this.stream = null;
  }

  isMediaSupported() {
    return !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia);
  }

  async startCamera() {
    if (!this.isMediaSupported()) {
      return { ok: false, reason: 'Camera API (getUserMedia) is unavailable in this browser or requires HTTPS/localhost.' };
    }
    this.stopCamera();

    const constraintsList = [
      { video: { facingMode: { ideal: 'environment' }, width: { ideal: 1280 }, height: { ideal: 720 } }, audio: false },
      { video: true, audio: false }
    ];

    let lastError = null;
    for (const constraints of constraintsList) {
      try {
        this.stream = await navigator.mediaDevices.getUserMedia(constraints);
        this.videoElement.srcObject = this.stream;
        await this.videoElement.play();
        this.videoElement.classList.remove('hidden');
        return { ok: true };
      } catch (err) {
        lastError = err;
      }
    }

    const denied = lastError && (lastError.name === 'NotAllowedError' || lastError.name === 'PermissionDeniedError');
    return {
      ok: false,
      denied,
      reason: denied
        ? 'Camera permission was denied. Enable camera access in browser settings or continue in 3D dark-lab mode.'
        : 'Unable to access a device camera. Continuing in 3D dark-lab mode.'
    };
  }

  stopCamera() {
    if (this.stream) {
      for (const track of this.stream.getTracks()) {
        track.stop();
      }
      this.stream = null;
    }
    if (this.videoElement) {
      this.videoElement.srcObject = null;
      this.videoElement.classList.add('hidden');
    }
  }
}
