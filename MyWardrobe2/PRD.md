# Project Requirements Document (PRD)  
**Mobile Application:** My Wardrobe  
**Target Platform:** Android  
**Document Version:** 1.0  
**Date:** April 18, 2025  

---

## 1. Project Goal
To create a mobile application that helps users manage their physical wardrobe by:
- Creating a customizable virtual wardrobe model
- Cataloguing clothes with assigned storage locations
- Quickly finding garments in the real wardrobe

---

## 2. Project Scope

### 2.1 Core Features
#### **Wardrobe Configuration**
- Defining a grid (e.g., 5x5 cells)
- Cell operations:
  - Merging adjacent cells
  - Splitting cells vertically/horizontally
  - Preserving the structure after resetting contents

#### **Clothes Management**
- Adding clothes via:
  - Taking photos (CameraX API)
  - Selecting from gallery
  - Automatic background removal (ML Kit)
- Assigning clothes to cells
- Moving clothes between cells (drag & drop)

#### **User Interface**
- Wardrobe grid view with clothing thumbnails
- Wardrobe editor with touch gestures
- Clothing details:
  - Fullscreen photo
  - Name
  - Location path (e.g., "Row 3, Column 2")

### 2.2 Limitations
- No cross-device synchronization (MVP version)
- Data stored locally only
- Only JPG/PNG image support

---

## 3. Detailed Requirements

### 3.1 Functional
| ID | Description | Priority |
|----|-------------|----------|
| FR01 | Ability to create a grid from 1x1 to 10x10 | High |
| FR02 | Save wardrobe model in JSON format | Medium |
| FR03 | Export wardrobe preview as PNG | Low |

### 3.2 Non-functional
| Parameter | Requirement |
|-----------|------------|
| Performance | <2s to load wardrobe view with 100+ clothes |
| Compatibility | Android 10+ |
| APK Size | <15 MB |

---

## 4. Technical Architecture
