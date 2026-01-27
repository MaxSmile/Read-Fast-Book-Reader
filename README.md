
# Read Fast - Android Book Reader

## Introduction
Welcome to Read Fast, an enhanced e-book reader designed to help you train and improve your speed reading skills. 
This project is an open-source rework of the well-known Android Book Reader, tailored to provide you with the tools necessary to read faster without sacrificing comprehension.

## Goal
Our aim is to create an app that not only serves as a comfortable e-book reader but also doubles as a personal reading coach, 
helping you break through your current reading speed limits. Whether you're a student looking to study more efficiently, 
a professional needing to quickly digest extensive reports, or simply a book lover wanting to get through your reading list faster, Read Fast is here for you.

## Features to achieve
- **Speed Reading Techniques**: Incorporates training methods and exercises to practice and master speed reading.
- **Customizable Settings**: Offers a personalized reading experience by allowing you to adjust reading speed, font size, and more.
- **Text Highlighting**: Features guided reading with highlighted text to promote a quicker pace and aid in visual tracking.
- **Progress Tracking**: Logs your reading sessions, enabling you to monitor your progress and see how your reading speed improves over time.

## Open Source Contribution
Read Fast is a community-driven project, and contributions are warmly welcomed. Whether it's through improving the codebase, designing user interfaces, or documenting, every bit of help is invaluable.

## Acknowledgments
This project builds upon the original Android Book Reader available at [Original Project](https://gitlab.com/axet/android-book-reader), and we are grateful to all the contributors of the original project for their groundwork.

## Book Reader

Book Reader simple UI. Based on many open-source projects:

  * FBReader (https://gitlab.com/axet/android-fbreader-library)
  * Pdfium (https://gitlab.com/axet/android-pdfium)
  * Djvulibre (https://gitlab.com/axet/android-djvulibre)
  * K2PdfOpt (https://gitlab.com/axet/android-k2pdfopt)

Supported formats: fb2, html, txt, epub, mobi, rtf, doc, pdf, djvu, cbr, cbz.

All the best in this world is free!

## Build Instructions

### Prerequisites
- Android SDK with API Level 35 (Android 15)
- JDK 17 or higher
- Gradle 8.11.1 (included via wrapper)

### Manual Build and Install

To build and install the debug version:

    ./gradlew installDebug

To build a release APK:

    ./gradlew assembleRelease

### Running Tests

To run unit tests:

    ./gradlew test

To run instrumented tests:

    ./gradlew connectedAndroidTest

## Translate

If you want to translate 'Book Reader' to your language  please read following:

  * [HOWTO-Translate.md](/docs/HOWTO-Translate.md)

## Screenshots

![shot](/docs/shot.png)


## How to Contribute
We welcome contributions of all kinds from the community. To contribute:

1. **Fork the repository** on GitHub.
2. **Create a new branch** for your changes.
3. **Make your changes** and test them.
4. **Submit a pull request** with a clear description of the improvements.

Please ensure your code adheres to the existing style to maintain the project's coherence. For more detailed instructions, please check our contribution guidelines.

## License
Read Fast - Android Book Reader is provided under the **GNU General Public License v3.0**. It's a copyleft license that allows for derivative work as long as it is under the same license. For more details, see the LICENSE file in the repository.

## Contact
Should you have any questions, suggestions, or issues, please feel free to contact us at **maxim@vasilkoff.com**. You can also find more contact options and support resources on our website at [vasilkoff.com](https://vasilkoff.com). We're here to assist and appreciate your feedback!