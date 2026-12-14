package com.example.data.remote

import com.google.firebase.firestore.FieldValue

object ConferenceSeedData {

    fun buildSessions(): List<Pair<String, Map<String, Any>>> = listOf(
        "lec_opening_implant" to mapOf(
            "title" to "Immediate Full-Arch Implant Loading: Digital Workflows",
            "type" to "LECTURE",
            "track" to "Implantology",
            "day" to "Day 1",
            "startTime" to "09:30",
            "endTime" to "11:00",
            "hall" to "Main Auditorium",
            "speakerName" to "Prof. Dr. Tarek El-Gendy",
            "speakerId" to "spk_tarek_elgendy",
            "description" to "Guided full-arch surgical planning, stackable guides, and photogrammetry protocols for predictable immediate loading.",
            "capacity" to 320L,
            "checkedInCount" to 0L,
            "cmeHours" to 2.0,
            "status" to "LIVE_NOW",
            "statusNote" to "Keynote opening session in progress",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "lec_endo_bioceramics" to mapOf(
            "title" to "Bioceramic Sealers & Minimally Invasive Endodontics",
            "type" to "LECTURE",
            "track" to "Endodontics",
            "day" to "Day 1",
            "startTime" to "11:30",
            "endTime" to "13:00",
            "hall" to "Hall A - Nile",
            "speakerName" to "Prof. Dr. Nadia Mansour",
            "speakerId" to "spk_nadia_mansour",
            "description" to "Preserving pericervical dentin with conservative access cavities, hydraulic condensation, and tricalcium silicate sealers.",
            "capacity" to 180L,
            "checkedInCount" to 0L,
            "cmeHours" to 1.5,
            "status" to "ON_TIME",
            "featured" to false,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ws_guided_implant" to mapOf(
            "title" to "Hands-on: 3D-Printed Surgical Guides & Sinus Lift",
            "type" to "WORKSHOP",
            "track" to "Implantology",
            "day" to "Day 1",
            "startTime" to "14:00",
            "endTime" to "17:00",
            "hall" to "Clinical Lab 1",
            "speakerName" to "Dr. Karim Abdelrahman",
            "speakerId" to "spk_karim_abdelrahman",
            "description" to "Practical CBCT-to-STL surgical guide verification and crestal sinus elevation on custom anatomical models.",
            "capacity" to 30L,
            "checkedInCount" to 0L,
            "cmeHours" to 3.0,
            "status" to "ON_TIME",
            "statusNote" to "Surgical kits prepared at stations",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "lec_digital_smile" to mapOf(
            "title" to "Esthetic Rehabilitation: Ultra-Thin Ceramic Veneers",
            "type" to "LECTURE",
            "track" to "Prosthodontics",
            "day" to "Day 2",
            "startTime" to "10:00",
            "endTime" to "11:30",
            "hall" to "Main Auditorium",
            "speakerName" to "Prof. Dr. Elena Rossi",
            "speakerId" to "spk_elena_rossi",
            "description" to "Facial-driven smile design, enamel preservation prep design, and adhesive cementation protocols.",
            "capacity" to 320L,
            "checkedInCount" to 0L,
            "cmeHours" to 2.0,
            "status" to "ON_TIME",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ws_microscope_endo" to mapOf(
            "title" to "Hands-on: Microscope-Assisted Broken File Retrieval",
            "type" to "WORKSHOP",
            "track" to "Endodontics",
            "day" to "Day 2",
            "startTime" to "13:00",
            "endTime" to "16:00",
            "hall" to "Microscope Lab 2",
            "speakerName" to "Prof. Dr. Nadia Mansour",
            "speakerId" to "spk_nadia_mansour",
            "description" to "Ultrasonic staging platforms and micro-tube retrieval techniques under high magnification.",
            "capacity" to 24L,
            "checkedInCount" to 0L,
            "cmeHours" to 3.0,
            "status" to "ON_TIME",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "lec_aligner_biomech" to mapOf(
            "title" to "Clear Aligner Biomechanics for Complex Malocclusions",
            "type" to "LECTURE",
            "track" to "Orthodontics",
            "day" to "Day 2",
            "startTime" to "14:00",
            "endTime" to "15:30",
            "hall" to "Hall B - Karnak",
            "speakerName" to "Dr. Omar El-Shazly",
            "speakerId" to "spk_omar_shazly",
            "description" to "Staging predictability, TADs integration, and attachment geometry for vertical and sagittal control.",
            "capacity" to 160L,
            "checkedInCount" to 0L,
            "cmeHours" to 1.5,
            "status" to "ON_TIME",
            "featured" to false,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ws_cadcam_chairside" to mapOf(
            "title" to "Hands-on: Chairside Intraoral Scanning & CAD Design",
            "type" to "WORKSHOP",
            "track" to "Digital Dentistry",
            "day" to "Day 2",
            "startTime" to "16:15",
            "endTime" to "18:15",
            "hall" to "Digital Studio 3",
            "speakerName" to "Dr. Karim Abdelrahman",
            "speakerId" to "spk_karim_abdelrahman",
            "description" to "Live intraoral scanning strategies, margin design, and same-day monolithic crown milling workflow.",
            "capacity" to 28L,
            "checkedInCount" to 0L,
            "cmeHours" to 2.5,
            "status" to "ON_TIME",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun buildSpeakers(): List<Pair<String, Map<String, Any>>> = listOf(
        "spk_tarek_elgendy" to mapOf(
            "name" to "Prof. Dr. Tarek El-Gendy",
            "title" to "Congress Chair & Professor of Oral Surgery",
            "affiliation" to "Qena University Faculty of Dentistry",
            "country" to "Egypt",
            "specialty" to "Implantology & Maxillofacial Surgery",
            "bio" to "Pioneer in digital full-arch rehabilitation and reconstructive bone grafting across Upper Egypt academic centers.",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "spk_nadia_mansour" to mapOf(
            "name" to "Prof. Dr. Nadia Mansour",
            "title" to "Head of Endodontics Department",
            "affiliation" to "Cairo University",
            "country" to "Egypt",
            "specialty" to "Microscopic Endodontics",
            "bio" to "International lecturer on bioceramic obturation and minimally invasive micro-endodontic retreatment.",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "spk_elena_rossi" to mapOf(
            "name" to "Prof. Dr. Elena Rossi",
            "title" to "Visiting Professor of Esthetic Dentistry",
            "affiliation" to "University of Milan",
            "country" to "Italy",
            "specialty" to "Prosthodontics & Esthetics",
            "bio" to "Author of 60+ peer-reviewed studies on adhesive ceramic restorations and digital smile architecture.",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "spk_karim_abdelrahman" to mapOf(
            "name" to "Dr. Karim Abdelrahman",
            "title" to "Director of Digital Dentistry Unit",
            "affiliation" to "South Valley University",
            "country" to "Egypt",
            "specialty" to "Digital Dentistry & CAD/CAM",
            "bio" to "Specializes in 3D-printed surgical guides, intraoral photogrammetry, and chairside digital workflows.",
            "featured" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "spk_omar_shazly" to mapOf(
            "name" to "Dr. Omar El-Shazly",
            "title" to "Associate Professor of Orthodontics",
            "affiliation" to "Alexandria University",
            "country" to "Egypt",
            "specialty" to "Clear Aligner Biomechanics",
            "bio" to "Clinical researcher focusing on skeletal anchorage and digital orthodontic staging.",
            "featured" to false,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun buildPartners(): List<Pair<String, Map<String, Any>>> = listOf(
        "ptr_nile_implant" to mapOf(
            "name" to "NileMed Implant Systems",
            "tier" to "DIAMOND",
            "category" to "Implantology & Guided Surgery",
            "description" to "Official Diamond Sponsor providing surgical kits and 3D-guided implant systems.",
            "boothNumber" to "Booth D-01",
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ptr_luxor_optics" to mapOf(
            "name" to "Luxor Dental Optics",
            "tier" to "DIAMOND",
            "category" to "Microscopes & Loupes",
            "description" to "High-magnification clinical microscopes powering Hands-on Lab 2.",
            "boothNumber" to "Booth D-02",
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ptr_pharos_digital" to mapOf(
            "name" to "Pharos Digital CAD/CAM",
            "tier" to "PLATINUM",
            "category" to "Intraoral Scanners & Milling",
            "description" to "Next-generation wireless intraoral scanners and chairside milling units.",
            "boothNumber" to "Booth P-04",
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ptr_qena_bio" to mapOf(
            "name" to "Upper Egypt Biomaterials",
            "tier" to "PLATINUM",
            "category" to "Bioceramics & Bone Grafts",
            "description" to "Clinically validated regenerative membranes and bioceramic endodontic sealers.",
            "boothNumber" to "Booth P-07",
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ptr_karnak_care" to mapOf(
            "name" to "Karnak Dental Instruments",
            "tier" to "GOLD",
            "category" to "Surgical & Endodontic Handpieces",
            "description" to "Precision titanium micro-surgical instruments and ultrasonic tips.",
            "boothNumber" to "Booth G-11",
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "ptr_redsea_align" to mapOf(
            "name" to "RedSea Clear Aligners",
            "tier" to "GOLD",
            "category" to "Digital Orthodontics",
            "description" to "Custom thermoformed clear aligner solutions and 3D treatment planning.",
            "boothNumber" to "Booth G-15",
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun buildAnnouncements(deanUid: String, deanName: String, deanEmail: String): List<Pair<String, Map<String, Any>>> = listOf(
        "ann_welcome_5th_idc" to mapOf(
            "title" to "Welcome to the 5th IDC Qena University",
            "message" to "Registration gates are open! Present your personal IDC5 QR Pass at the Main Auditorium & workshop labs to earn verified CME hours.",
            "category" to "HIGHLIGHT",
            "hall" to "Main Auditorium",
            "authorName" to deanName,
            "authorEmail" to deanEmail,
            "authorUid" to deanUid,
            "urgent" to false,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp()
        ),
        "ann_hands_on_kits" to mapOf(
            "title" to "Hands-on Workshop Check-In Opens 15 Mins Early",
            "message" to "Participants registered for Guided Implantology & Microscope Endodontics should verify their QR pass at Clinical Lab 1 & Lab 2 doors.",
            "category" to "HALL_ALERT",
            "hall" to "Clinical Lab 1",
            "authorName" to deanName,
            "authorEmail" to deanEmail,
            "authorUid" to deanUid,
            "urgent" to true,
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
}
