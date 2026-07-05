// src/components/AmbientBackground.jsx
// Subtle Three.js particle field that drifts behind the entire app.
// Pure decoration — no interaction, no logic impact, very low opacity.
import React, { useRef, useEffect } from 'react';
import * as THREE from 'three';
import { useTheme } from '../contexts/ThemeContext';

const AmbientBackground = () => {
  const mountRef = useRef(null);
  const { isDark } = useTheme();

  useEffect(() => {
    const mount = mountRef.current;
    if (!mount) return;

    const width  = window.innerWidth;
    const height = window.innerHeight;

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(60, width / height, 0.1, 100);
    camera.position.z = 18;

    const renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
    renderer.setSize(width, height);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    mount.appendChild(renderer.domElement);

    // ── Particle field: soft pastel dots drifting slowly ──────────────────
    const COUNT = 140;
    const positions = new Float32Array(COUNT * 3);
    const colorsArr = new Float32Array(COUNT * 3);

    // Palette: lavender, blush pink, peach, sky blue, violet — matches container theme
    const palette = isDark
      ? [[0.55,0.42,0.85], [0.85,0.55,0.70], [0.85,0.62,0.40], [0.45,0.62,0.85], [0.65,0.45,0.85]]
      : [[0.72,0.62,0.92], [0.92,0.72,0.82], [0.94,0.78,0.58], [0.65,0.78,0.92], [0.78,0.62,0.92]];

    for (let i = 0; i < COUNT; i++) {
      positions[i * 3]     = (Math.random() - 0.5) * 32;
      positions[i * 3 + 1] = (Math.random() - 0.5) * 20;
      positions[i * 3 + 2] = (Math.random() - 0.5) * 16;

      const c = palette[Math.floor(Math.random() * palette.length)];
      colorsArr[i * 3] = c[0];
      colorsArr[i * 3 + 1] = c[1];
      colorsArr[i * 3 + 2] = c[2];
    }

    const geometry = new THREE.BufferGeometry();
    geometry.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    geometry.setAttribute('color', new THREE.BufferAttribute(colorsArr, 3));

    const material = new THREE.PointsMaterial({
      size: 0.32,
      vertexColors: true,
      transparent: true,
      opacity: 0.85,
      sizeAttenuation: true,
    });

    const points = new THREE.Points(geometry, material);
    scene.add(points);

    // ── Animation loop ──────────────────────────────────────────────────
    let frameId;
    const clock = new THREE.Clock();

    const animate = () => {
      const t = clock.getElapsedTime();
      points.rotation.y = t * 0.015;
      points.rotation.x = Math.sin(t * 0.05) * 0.05;
      points.position.y = Math.sin(t * 0.1) * 0.4;
      renderer.render(scene, camera);
      frameId = requestAnimationFrame(animate);
    };
    animate();

    // ── Resize handling ─────────────────────────────────────────────────
    const handleResize = () => {
      const w = window.innerWidth, h = window.innerHeight;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    };
    window.addEventListener('resize', handleResize);

    return () => {
      cancelAnimationFrame(frameId);
      window.removeEventListener('resize', handleResize);
      geometry.dispose();
      material.dispose();
      renderer.dispose();
      if (mount.contains(renderer.domElement)) mount.removeChild(renderer.domElement);
    };
  }, [isDark]);

  return <div ref={mountRef} className="pb-bg-canvas" aria-hidden="true" />;
};

export default AmbientBackground;