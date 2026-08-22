---
name: Aura Flow
colors:
  surface: '#fff8f7'
  surface-dim: '#edd5d3'
  surface-bright: '#fff8f7'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#fff0ef'
  surface-container: '#ffe9e7'
  surface-container-high: '#fbe3e1'
  surface-container-highest: '#f5dddb'
  on-surface: '#251818'
  on-surface-variant: '#584140'
  inverse-surface: '#3b2d2c'
  inverse-on-surface: '#ffedeb'
  outline: '#8c706f'
  outline-variant: '#e0bfbd'
  surface-tint: '#ae2f34'
  primary: '#8d151f'
  on-primary: '#ffffff'
  primary-container: '#ae2f34'
  on-primary-container: '#ffcdca'
  inverse-primary: '#ffb3b0'
  secondary: '#005db8'
  on-secondary: '#ffffff'
  secondary-container: '#619efd'
  on-secondary-container: '#00346c'
  tertiary: '#5d386c'
  on-tertiary: '#ffffff'
  tertiary-container: '#765085'
  on-tertiary-container: '#f3cbff'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#ffdad8'
  primary-fixed-dim: '#ffb3b0'
  on-primary-fixed: '#410006'
  on-primary-fixed-variant: '#8c151f'
  secondary-fixed: '#d6e3ff'
  secondary-fixed-dim: '#aac7ff'
  on-secondary-fixed: '#001b3e'
  on-secondary-fixed-variant: '#00468d'
  tertiary-fixed: '#f8d8ff'
  tertiary-fixed-dim: '#e4b7f3'
  on-tertiary-fixed: '#2d0a3d'
  on-tertiary-fixed-variant: '#5d386c'
  background: '#fff8f7'
  on-background: '#251818'
  surface-variant: '#f5dddb'
  menstrual: '#FF6B6B'
  follicular: '#4D96FF'
  ovulation: '#9B72AA'
  luteal: '#86A3B1'
  creamy-white: '#FCFAFA'
  deep-charcoal: '#1A1111'
typography:
  display-day:
    fontFamily: Quicksand
    fontSize: 80px
    fontWeight: '700'
    lineHeight: 90px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Quicksand
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
  headline-lg-mobile:
    fontFamily: Quicksand
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
  headline-md:
    fontFamily: Quicksand
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
  body-lg:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '400'
    lineHeight: 28px
  body-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  label-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 20px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
rounded:
  sm: 0.5rem
  DEFAULT: 1rem
  md: 1.5rem
  lg: 2rem
  xl: 3rem
  full: 9999px
spacing:
  base-unit: 8px
  gap-element: 16px
  margin-container: 24px
  margin-section: 40px
---

## Brand & Style

The design system is centered on empathy, biological rhythm, and emotional tranquility. It demystifies health tracking by replacing clinical coldness with a "Gentle-Tech" aesthetic—a sophisticated blend of **Soft Minimalism** and **Glassmorphism**. The UI is designed to feel like a "deep breath," prioritizing a slow-living philosophy over the high-energy urgency typical of health applications.

The visual language utilizes soft diffusion, organic movement, and generous negative space to create a safe, non-judgmental digital environment. In light mode, the experience is airy and clear; in dark mode, it transforms into a "Night-Flow" experience—a protective, cocoon-like sanctuary that reduces cognitive load and eye strain. The primary emotional response is "calm clarity," ensuring users feel held and supported rather than managed.

## Colors

The palette is both functional and symbolic, mapping colors to the four phases of the biological cycle. Interactive elements and "Aura" accents should dynamically adopt the color of the user's current phase to provide immediate context.

### Cycle Phases
- **Menstrual (Active):** `#FF6B6B` (Warm Coral) – Evokes warmth and care.
- **Follicular:** `#4D96FF` (Soft Sky) – Represents rising energy and clarity.
- **Ovulation:** `#9B72AA` (Deep Lavender) – Represents peak vitality.
- **Luteal:** `#86A3B1` (Sage Blue-Green) – A grounding, cooling tone.

### Modes
- **Light (Default):** Uses `creamy-white` (`#FCFAFA`) as the base to reduce eye strain compared to pure white.
- **Dark:** Uses `deep-charcoal` (`#1A1111`) as the base. In this mode, phase colors should use slightly lower saturation and higher lightness to ensure they "glow" without vibrating against the dark canvas.

## Typography

The design system employs a dual-font strategy to balance emotion with utility. 

- **Quicksand** is used for headlines and the primary "Day Count" display. Its rounded terminals and friendly geometry reinforce the approachable brand personality.
- **Inter** is used for body text and data-heavy labels. Its neutral, high-legibility structure ensures that health information is easy to digest.

The "Display Day" style is the focal point of the dashboard. Line heights are intentionally generous across all levels to maintain a sense of spaciousness and prevent the interface from feeling crowded.

## Layout & Spacing

The layout follows a fluid, "Floating" philosophy. Elements are not confined to rigid grids but are allowed significant padding to "breathe."

- **Grid:** A 12-column fluid grid for desktop and a single-column stack for mobile.
- **Mobile:** A single-column flow with centered focus. The main cycle ring should occupy the top third of the screen.
- **Vertical Rhythm:** Elements are separated by 16px or 24px increments. Avoid hard horizontal dividers; use whitespace and subtle background shifts to delineate sections.
- **Margins:** Consistent 24px horizontal margins provide a spacious, framed feel on mobile devices.

## Elevation & Depth

Hierarchy is conveyed through **Tonal Layers** and **Diffusion** rather than traditional heavy shadows.

- **The Aura Effect:** Cards and primary containers feature a 20px to 30px feathered glow at the top edge, tinted with the current phase color (15% opacity in Light, 25% in Dark). This creates a "breathing" sensation.
- **Surface Layers:** In Light mode, elevated cards use pure white with a very soft, 32px blur shadow at 4% opacity. In Dark mode, depth is achieved by lightening the surface color (e.g., from `surface-dim` to `surface-container`).
- **Glassmorphism:** Navigation bars use 80% opacity with a 12px backdrop blur to maintain spatial context.
- **Interactive Depth:** When pressed, elements should subtly scale down (98%) for a tactile, "squishy" feel, rather than changing shadow depth.

## Shapes

The shape language is strictly organic and "Pill-shaped." To reinforce the gentle and non-threatening persona, there are no sharp corners allowed in the design system.

- **Primary Containers:** Dashboard cards must use `rounded-xl` (1.5rem / 24px) at a minimum.
- **Interactive Elements:** Buttons, tags, and input fields must be full capsules (`rounded-full`).
- **Progress Indicators:** Must be circular or use highly rounded caps. Square ends on strokes are prohibited.

## Components

### Buttons
- **Primary:** Full pill capsule. Background uses the current cycle phase color. Text is white. Instead of a shadow, use a subtle outer glow of the same phase color.
- **Secondary:** Outlined pill capsule. 1.5px solid border and text using the phase color.

### Aura Cards
The signature container for insights. Feature a `rounded-xl` radius. The top edge includes a linear gradient "aura" fading from the phase color into the card background. In Dark mode, the aura should feel like a soft, luminescent pulse.

### Circular Progress Rings
Used for tracking. Segments represent the four phases. The active phase segment is thicker and has a soft outer glow; inactive phases are semi-transparent.

### Input Fields
Soft backgrounds with no initial borders (`#F1F2F6` in Light, `surface-dim` in Dark). On focus, a 2px soft-colored border in the current phase color fades in.

### Symptom Chips
Small, pill-shaped capsules. When selected, they transition to the phase color with a slight "pop" scale animation. In Dark mode, selected chips emit a small tinted shadow to indicate they are active.

### List Items
Avoid dividers. Separate items with 12px of vertical space. Use a very subtle background shift to distinguish items from the main page surface.