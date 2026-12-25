package com.example.data

data class OpenSourceLibrary(
    val name: String,
    val version: String,
    val organization: String,
    val licenseType: String,
    val copyrightNotice: String,
    val licenseText: String
)

private const val APACHE_2_TEXT = """Apache License
Version 2.0, January 2004
http://www.apache.org/licenses/

Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the License. You may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0.

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License."""

private const val SIL_OFL_TEXT = """SIL Open Font License, Version 1.1
http://scripts.sil.org/OFL

Permission is hereby granted, free of charge, to any person obtaining a copy of the Font Software, to use, study, copy, merge, embed, modify, redistribute, and sell modified and unmodified copies of the Font Software, subject to the conditions in the SIL Open Font License 1.1. The Font Software is provided "AS IS", without warranty of any kind."""

/** Verified list of dependencies actually configured in gradle/libs.versions.toml and app/build.gradle.kts. */
val VERIFIED_OPEN_SOURCE_LIBRARIES: List<OpenSourceLibrary> = listOf(
    OpenSourceLibrary(
        name = "AndroidX Core KTX",
        version = "1.18.0",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Jetpack Compose BOM & UI",
        version = "2026.06.01",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Jetpack Compose Material 3 & Icons",
        version = "Compose BOM 2026.06.01",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "AndroidX Activity Compose",
        version = "1.10.1",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "AndroidX Lifecycle (Runtime & ViewModel)",
        version = "2.8.7",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "AndroidX Navigation Compose",
        version = "2.8.9",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "AndroidX Room (Runtime, KTX & Compiler)",
        version = "2.7.0",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "AndroidX DataStore Preferences",
        version = "1.1.7",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Kotlin Coroutines (Core & Android)",
        version = "1.10.2",
        organization = "JetBrains s.r.o.",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright 2016-2026 JetBrains s.r.o.",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Coil Compose",
        version = "2.7.0",
        organization = "Coil Contributors",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright 2024 Coil Contributors",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Retrofit & Moshi Converter",
        version = "2.12.0",
        organization = "Square, Inc.",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright 2013 Square, Inc.",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "OkHttp",
        version = "4.10.0",
        organization = "Square, Inc.",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright 2019 Square, Inc.",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Moshi (Kotlin & Codegen)",
        version = "1.15.2",
        organization = "Square, Inc.",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright 2015 Square, Inc.",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Plus Jakarta Sans Font",
        version = "Google Fonts v12",
        organization = "Tokotype",
        licenseType = "SIL Open Font License 1.1",
        copyrightNotice = "Copyright (c) Tokotype",
        licenseText = SIL_OFL_TEXT
    ),
    OpenSourceLibrary(
        name = "JetBrains Mono Font",
        version = "Google Fonts v24",
        organization = "JetBrains s.r.o.",
        licenseType = "SIL Open Font License 1.1",
        copyrightNotice = "Copyright 2020 The JetBrains Mono Project Authors",
        licenseText = SIL_OFL_TEXT
    ),
    OpenSourceLibrary(
        name = "Firebase BoM (Firestore & Auth)",
        version = "35.1.0",
        organization = "Google LLC",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright Google LLC",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "AndroidX Credentials & Play Services Auth",
        version = "1.5.0",
        organization = "Google / Android Open Source Project",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright (C) The Android Open Source Project",
        licenseText = APACHE_2_TEXT
    ),
    OpenSourceLibrary(
        name = "Google Identity (GoogleId)",
        version = "1.1.1",
        organization = "Google LLC",
        licenseType = "Apache License 2.0",
        copyrightNotice = "Copyright Google LLC",
        licenseText = APACHE_2_TEXT
    )
)
