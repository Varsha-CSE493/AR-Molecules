/**
 * Manages WebRTC getUserMedia camera access for fallback AR overlay and capability checks.
 * Automatically prefers the rear (environment) camera on phones/tablets and the webcam on laptops/desktops,
 * and supports cycling through available video input devices.
 */
export function isMobilePlatform() {
  if (navigator.userAgentData && typeof navigator.userAgentData.mobile === 'boolean') {
    return navigator.userAgentData.mobile;
  }
  const ua = navigator.userAgent || '';
  if (/Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini/i.test(ua)) {
    return true;
  }
  return Boolean(
    navigator.maxTouchPoints > 1 &&
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(pointer: coarse)').matches
  );
}

export class CameraController {
  constructor(videoElement) {
    this.videoElement = videoElement;
    this.stream = null;
    this.devices = [];
    this.activeDeviceId = null;
  }

  isMediaSupported() {
    return !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia);
  }

  async refreshDevices() {
    if (!navigator.mediaDevices || !navigator.mediaDevices.enumerateDevices) {
      this.devices = [];
      return [];
    }
    try {
      const all = await navigator.mediaDevices.enumerateDevices();
      this.devices = all.filter((d) => d.kind === 'videoinput');
    } catch {
      this.devices = [];
    }
    return this.devices;
  }

  _buildConstraintsQueue(preferredDeviceId = null) {
    if (preferredDeviceId) {
      return [
        {
          video: {
            deviceId: { exact: preferredDeviceId },
            width: { ideal: 1280 },
            height: { ideal: 720 }
          },
          audio: false
        },
        { video: { deviceId: { exact: preferredDeviceId } }, audio: false }
      ];
    }

    if (isMobilePlatform()) {
      return [
        {
          video: {
            facingMode: { exact: 'environment' },
            width: { ideal: 1280 },
            height: { ideal: 720 }
          },
          audio: false
        },
        {
          video: {
            facingMode: { ideal: 'environment' },
            width: { ideal: 1280 },
            height: { ideal: 720 }
          },
          audio: false
        },
        { video: true, audio: false }
      ];
    }

    // Laptop / Desktop: prefer integrated or USB webcam
    return [
      {
        video: {
          facingMode: { ideal: 'user' },
          width: { ideal: 1280 },
          height: { ideal: 720 }
        },
        audio: false
      },
      {
        video: { width: { ideal: 1280 }, height: { ideal: 720 } },
        audio: false
      },
      { video: true, audio: false }
    ];
  }

  async _openStream(constraints) {
    this.stream = await navigator.mediaDevices.getUserMedia(constraints);
    if (this.videoElement) {
      this.videoElement.setAttribute('playsinline', '');
      this.videoElement.setAttribute('autoplay', '');
      this.videoElement.muted = true;
      this.videoElement.srcObject = this.stream;
      await this.videoElement.play();
      this.videoElement.classList.remove('hidden');
    }
  }

  async startCamera(preferredDeviceId = null) {
    if (
      typeof window !== 'undefined' &&
      window.isSecureContext === false &&
      location.hostname !== 'localhost' &&
      location.hostname !== '127.0.0.1'
    ) {
      return {
        ok: false,
        reason:
          'Camera access requires HTTPS (or http://localhost). Open the HTTPS deployment link or localhost to enable the camera.'
      };
    }

    if (!this.isMediaSupported()) {
      return {
        ok: false,
        reason:
          'Camera API (getUserMedia) is unavailable in this browser or requires HTTPS/localhost.'
      };
    }

    this.stopCamera();

    const constraintsList = this._buildConstraintsQueue(preferredDeviceId);
    let lastError = null;
    for (const constraints of constraintsList) {
      try {
        await this._openStream(constraints);
        lastError = null;
        break;
      } catch (err) {
        lastError = err;
        this.stopCamera();
      }
    }

    if (!this.stream) {
      const denied =
        lastError &&
        (lastError.name === 'NotAllowedError' || lastError.name === 'PermissionDeniedError');
      return {
        ok: false,
        denied,
        reason: denied
          ? 'Camera permission was denied. Enable camera access in browser settings or continue in 3D dark-lab mode.'
          : 'Unable to access a device camera. Continuing in 3D dark-lab mode.'
      };
    }

    const mobile = isMobilePlatform();
    await this.refreshDevices();

    let activeTrack = this.stream.getVideoTracks()[0];
    let settings = activeTrack ? activeTrack.getSettings() : {};
    this.activeDeviceId = settings.deviceId || preferredDeviceId || null;

    // On mobile, if the default stream didn't pick a rear camera and labels reveal one, switch to it
    if (!preferredDeviceId && mobile && this.devices.length > 1 && settings.facingMode !== 'environment') {
      const rearDevice = this.devices.find((d) =>
        /back|rear|environment/i.test(d.label || '')
      );
      if (rearDevice && rearDevice.deviceId && rearDevice.deviceId !== this.activeDeviceId) {
        try {
          this.stopCamera();
          await this._openStream({
            video: {
              deviceId: { exact: rearDevice.deviceId },
              width: { ideal: 1280 },
              height: { ideal: 720 }
            },
            audio: false
          });
          activeTrack = this.stream.getVideoTracks()[0];
          settings = activeTrack ? activeTrack.getSettings() : {};
          this.activeDeviceId = settings.deviceId || rearDevice.deviceId;
        } catch {
          // Keep original camera stream if explicit switch fails
          if (!this.stream) {
            return this.startCamera(this.activeDeviceId);
          }
        }
      }
    }

    const activeDevice = this.devices.find((d) => d.deviceId === this.activeDeviceId);
    const label = (activeTrack && activeTrack.label) || (activeDevice && activeDevice.label) || '';
    const facingMode = settings.facingMode || (mobile ? 'environment' : 'user');

    return {
      ok: true,
      isMobile: mobile,
      facingMode,
      deviceLabel: label,
      deviceCount: this.devices.length
    };
  }

  async switchCamera() {
    await this.refreshDevices();
    if (this.devices.length < 2) {
      return { ok: false, reason: 'Only one camera detected on this device.' };
    }
    const idx = this.devices.findIndex((d) => d.deviceId === this.activeDeviceId);
    const next = this.devices[(idx + 1) % this.devices.length];
    return this.startCamera(next.deviceId);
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
