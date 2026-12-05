# AR Molecules – Explore Chemistry in Augmented Reality

Interactive WebAR chemistry laboratory built with **HTML5**, **CSS3**, **ES6+ JavaScript**, **Three.js**, **WebXR Device API (`hit-test`)**, **WebRTC (`getUserMedia`)**, and **Chart.js**.

## Features

- **Markerless WebXR AR Laboratory**: Detects surfaces with WebXR `hit-test` and lets users place, select, move, scale, rotate, remove, and react molecules in real space.
- **Graceful Camera Fallback**: Uses live `getUserMedia` camera background—automatically selecting the rear (`environment`) camera on phones/tablets and the webcam on laptops/desktops, with a Switch Camera toggle for multi-camera devices—plus touch-based 3D molecule placement, drag positioning, pinch/scroll zoom, and clear mode labeling.
- **13-Molecule 3D Library**: Water (`H₂O`), Carbon dioxide (`CO₂`), Oxygen (`O₂`), Hydrogen (`H₂`), Methane (`CH₄`), Ammonia (`NH₃`), Nitrogen (`N₂`), Glucose (`C₆H₁₂O₆`), Ethanol (`C₂H₅OH`), Sodium chloride (`NaCl`), Ozone (`O₃`), Sulfur dioxide (`SO₂`), and Hydrogen chloride (`HCl`).
- **3D Molecule Explorer**: Orbit, zoom, pan, and tap any individual atom to inspect its element properties and chemical role.
- **Chemical Reaction Lab (8-Stage Animation)**: Balanced simulations for Water formation, CO₂ formation, Methane combustion, Hydrogen combustion, Photosynthesis, Ammonia synthesis (Haber-Bosch), and Ozone formation, complete with Play/Pause/Resume/Restart, Speed control, Timeline scrubber, and Chart.js atom conservation charts.
- **Build Your Reaction**: Interactive stoichiometry workspace validating balanced combinations and atom conservation.
- **Learning Center & Chemistry Quiz**: Core chemistry concepts and an 8-question interactive quiz with explanations.

## Local Setup

> Camera (`getUserMedia`) and WebXR require **HTTPS** or **`http://localhost`**.

### Option 1: Python Static Server
```bash
cd ar-molecules
python3 -m http.server 8080
```
Open `http://localhost:8080` in Chrome, Edge, or Android Chrome.

### Option 2: Docker (Nginx)
```bash
cd ar-molecules
docker build -t ar-molecules-web .
docker run -p 8080:80 ar-molecules-web
```
Open `http://localhost:8080`.

### Option 3: GitHub Pages or Vercel
- **GitHub Pages**: Publish the `ar-molecules/` directory directly (all asset paths are relative).
- **Vercel**: Deploy `ar-molecules/` as a static site (Output Directory: `.`, no build command needed). HTTPS is provisioned automatically for camera & WebXR access.
