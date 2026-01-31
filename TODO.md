# Project TODO List

## 1. [ ] Update Gradle Version

**Description:** Upgrade the Gradle version used in the project to a more recent, stable version to ensure compatibility with modern Android development standards.

**Details:** 
- Current Gradle version appears to be quite old (based on the build.gradle file showing older versions)
- Need to update both the wrapper version and the classpath dependency
- Should be compatible with the existing Kotlin version (1.9.23) or update Kotlin as well
- Verify compatibility with existing project structure and dependencies

**Acceptance Criteria:**
- [ ] Gradle wrapper is updated to a recent stable version (e.g., 8.0+)
- [ ] Gradle plugin classpath dependency is updated in build.gradle
- [ ] Project builds successfully after the upgrade
- [ ] No breaking changes introduced by the upgrade
- [ ] All existing functionality remains intact

## 2. [ ] Update Android SDK Versions

**Description:** Update the target SDK, compile SDK, and build tools versions to more recent standards.

**Details:**
- Check current targetSdkVersion, compileSdkVersion in app/build.gradle
- Update to latest stable Android SDK versions
- Ensure compatibility with minimum SDK requirements
- Test on various API levels to ensure backward compatibility

**Acceptance Criteria:**
- [ ] Target SDK is updated to latest stable version
- [ ] Compile SDK is updated to match target SDK
- [ ] Build tools are updated to latest compatible version
- [ ] App compiles and runs without errors
- [ ] All features work as expected after update

## 3. [ ] Modernize Kotlin Code

**Description:** Review and update Kotlin code to use modern Kotlin features and Android development best practices.

**Details:**
- Update Kotlin coroutines usage to latest patterns
- Implement modern Android Architecture Components
- Use View Binding instead of findViewById where applicable
- Apply Kotlin Coroutines Flow where appropriate
- Update to modern AndroidX libraries

**Acceptance Criteria:**
- [ ] Code uses modern Kotlin syntax and patterns
- [ ] Deprecated methods and classes are replaced
- [ ] Architecture follows current Android best practices
- [ ] Performance improvements are realized
- [ ] Code quality metrics improve

## 4. [ ] Update Dependencies

**Description:** Audit and update third-party libraries and dependencies to their latest stable versions.

**Details:**
- Review all dependencies in app/build.gradle
- Update to latest stable versions where possible
- Check for deprecated or unmaintained libraries
- Ensure compatibility between different library versions
- Test for any breaking changes after updates

**Acceptance Criteria:**
- [ ] All dependencies are updated to latest stable versions
- [ ] No security vulnerabilities remain in dependencies
- [ ] App compiles and runs correctly after updates
- [ ] Dependency conflicts are resolved
- [ ] Performance is maintained or improved

## 5. [ ] Add Unit and Integration Tests

**Description:** Implement comprehensive testing to ensure code quality and prevent regressions.

**Details:**
- Add unit tests for business logic
- Implement integration tests for critical flows
- Add UI tests for main user interactions
- Set up continuous integration pipeline
- Define test coverage goals

**Acceptance Criteria:**
- [ ] Unit tests cover core business logic
- [ ] Integration tests verify main workflows
- [ ] UI tests validate key user interactions
- [ ] Test coverage meets defined thresholds
- [ ] Tests pass consistently in CI environment

## 6. [ ] Improve Code Documentation

**Description:** Enhance code documentation to improve maintainability and understanding.

**Details:**
- Add KDoc comments to public APIs
- Document complex algorithms and business logic
- Update README with current setup instructions
- Add inline comments for complex code sections
- Create architectural documentation

**Acceptance Criteria:**
- [ ] All public methods/classes have KDoc documentation
- [ ] Complex code sections are properly explained
- [ ] README is updated with current build instructions
- [ ] Architecture documentation is created
- [ ] Code is more maintainable due to documentation

## 7. [ ] Optimize Performance

**Description:** Profile and optimize the application performance for better user experience.

**Details:**
- Analyze memory usage and fix potential leaks
- Optimize rendering performance in book reader components
- Improve startup time and responsiveness
- Optimize image handling and caching
- Profile network usage and optimize where possible

**Acceptance Criteria:**
- [ ] Memory usage is optimized
- [ ] Rendering performance is improved
- [ ] Startup time is reduced
- [ ] App responds quickly to user interactions
- [ ] Battery consumption is optimized

## 8. [ ] Implement Advanced Speed Reading Features

**Description:** Add advanced speed reading capabilities to help users read faster and more efficiently, including several evidence-based techniques for improving reading speed and comprehension.

**Details:**
- Implement a speed reading window that shows a limited number of words (typically 1-5) at a fixed focal point with adjustable presentation speed (words per minute)
- Add auto-scrolling functionality with customizable speed settings (starting from 100 WPM up to 1500+ WPM) and acceleration patterns (linear, exponential, or user-defined curves)
- Develop Spritz-style reading where words appear sequentially in the same fixed position (optimal recognition point) to eliminate eye saccades
- Create a reading progress indicator showing current reading speed in WPM and comprehension metrics
- Add reading speed tracking with statistics and analytics including average reading speed, time spent reading, and comprehension scores
- Implement distraction-free mode with minimal interface (only essential controls, no sidebar, no notifications)
- Add reading timer with configurable reading goals (time-based or page/chapter-based) and break reminders
- Integrate with the existing FBReaderView widget to overlay speed reading features
- Ensure compatibility with all supported book formats (PDF, EPUB, FB2, etc.)

**Acceptance Criteria:**
- [ ] Speed reading window displays words at adjustable speeds (100-1500 WPM) with fixed focal point
- [ ] Auto-scrolling works with customizable speed and acceleration patterns
- [ ] Spritz-style reading option is available and functional
- [ ] Reading speed tracking is implemented with historical analytics dashboard
- [ ] Distraction-free mode hides all non-essential UI elements
- [ ] Reading timer with goals and break reminders is functional
- [ ] All features are integrated smoothly into the existing UI without breaking current functionality
- [ ] Performance remains optimal even with speed reading features enabled
- [ ] Features work consistently across all supported book formats

## 9. [ ] Add AI-Powered Features

**Description:** Implement artificial intelligence features to enhance the reading experience using modern AI services and APIs to provide intelligent assistance to readers.

**Details:**
- Develop AI-powered book summarization for books, chapters, or sections using a suitable AI service (OpenAI GPT, Claude, or similar)
- Create AI-powered explanations for complex content and difficult passages with the ability to explain concepts at different difficulty levels
- Build a chat interface to allow users to ask questions about the book content with context-aware responses
- Implement intelligent vocabulary enhancement tools with AI-powered word definitions, synonyms, and example usage
- Integrate real-time translation of content to user's preferred language using translation APIs
- Create AI-powered reading comprehension assessments with adaptive quizzes that adjust difficulty based on user performance
- Add AI-powered content recommendations based on reading history and preferences
- Implement intelligent bookmarking that suggests important passages to bookmark
- Add AI-powered text simplification for complex passages

**Acceptance Criteria:**
- [ ] Book summarization feature generates coherent summaries at book, chapter, and section levels
- [ ] Content explanation feature works for complex passages with adjustable detail levels
- [ ] Chat interface to the book provides contextually relevant answers to user questions
- [ ] Vocabulary enhancement tools provide accurate definitions and examples
- [ ] Content translation works in real-time with high accuracy
- [ ] Comprehension assessment quizzes adapt to user performance
- [ ] Content recommendations are personalized based on reading history
- [ ] Intelligent bookmarking suggests relevant passages
- [ ] Text simplification makes complex content more accessible
- [ ] All AI features integrate well with the existing app and respect user privacy
- [ ] AI features are optional and can be disabled by the user

## 10. [ ] Expand Format Support

**Description:** Add support for additional popular book formats to increase the app's versatility and reach a wider audience of readers with different preferences.

**Details:**
- Research and implement support for AZW3 (Amazon KF8 format) using appropriate libraries or conversion methods
- Add support for LIT (Microsoft Reader format) through compatible libraries or format conversion
- Include support for LRF (Sony Librie format) using appropriate parsing libraries
- Add support for PRC (Palm DOC legacy format) including both original and HUFFDIC compressed variants
- Include support for TCR (Text Compressed Resource format) with proper decompression handling
- Ensure all new formats integrate with the existing plugin architecture
- Test each new format for proper text rendering, metadata extraction, and navigation
- Update the file type detection system to recognize these new formats
- Verify that all existing features (search, bookmarks, TOC) work with new formats

**Acceptance Criteria:**
- [ ] AZW3 format is supported with proper text rendering and metadata extraction
- [ ] LIT format is supported with proper text rendering and metadata extraction
- [ ] LRF format is supported with proper text rendering and metadata extraction
- [ ] PRC format is supported with proper text rendering and metadata extraction
- [ ] TCR format is supported with proper text rendering and decompression
- [ ] All new formats integrate seamlessly with existing functionality (search, bookmarks, TOC)
- [ ] Performance remains optimal after adding new formats
- [ ] New formats follow the same plugin architecture as existing ones
- [ ] File type detector recognizes all new formats correctly

## 11. [ ] Enhance Text-to-Speech Functionality

**Description:** Improve and expand the text-to-speech capabilities of the app to provide an enhanced audio reading experience with advanced controls and customization.

**Details:**
- Complete implementation of TTS functionality referenced in the code but not fully implemented
- Add voice customization options including voice type (male/female/various accents), speed (0.5x to 2x), and pitch adjustment
- Implement TTS for all supported book formats (PDF, EPUB, FB2, etc.) with proper text extraction
- Add comprehensive TTS controls including play/pause, skip forward/backward, speed adjustment during playback, and voice selection
- Support for bookmarks and position saving during TTS playback (pause/resume from same position)
- Add TTS quality settings (different synthesis quality levels for performance vs quality trade-offs)
- Implement TTS for specific selections (selected text, current page/chapter)
- Add TTS queue for multiple books or chapters
- Include TTS settings persistence across app sessions

**Acceptance Criteria:**
- [ ] TTS functionality is fully implemented and works reliably
- [ ] Voice customization options (type, speed, pitch) are available and functional
- [ ] TTS works across all supported formats with accurate text extraction
- [ ] TTS controls are user-friendly and responsive with skip/seek functionality
- [ ] Position saving works during TTS playback allowing pause/resume from same position
- [ ] TTS quality settings can be adjusted based on user preference
- [ ] TTS works for selected text and specific sections
- [ ] TTS queue functionality works for multiple items
- [ ] TTS settings are persisted between app sessions
- [ ] TTS performs well without significant performance degradation

## 12. [ ] Add Note Taking and Highlighting Features

**Description:** Allow users to add personal notes and highlight important text sections to enhance their reading experience and enable better information retention.

**Details:**
- Implement highlighting functionality for text passages across all supported formats with color options
- Add rich note-taking capability linked to specific parts of books with text formatting options
- Create annotation management system with organization by book, chapter, or tags
- Enable export of annotations and notes in various formats (JSON, text, etc.)
- Add search functionality for user annotations across all books
- Implement annotation synchronization across devices (if cloud sync is available)
- Add annotation sharing capabilities (selective sharing of highlights and notes)
- Include annotation backup and restore functionality
- Add annotation statistics (number of highlights per book, most highlighted sections, etc.)
- Implement annotation filtering by type (highlight, note, bookmark)

**Acceptance Criteria:**
- [ ] Text highlighting is implemented across all formats with multiple color options
- [ ] Rich note-taking functionality is available with formatting options
- [ ] Annotations can be managed, organized, and searched effectively
- [ ] Annotations can be exported in multiple formats
- [ ] Search for annotations works across the entire library
- [ ] Annotation synchronization works if cloud features are available
- [ ] Annotation sharing functionality works as intended
- [ ] Backup and restore of annotations works properly
- [ ] Annotation statistics are available and accurate
- [ ] Annotation filtering by type and other criteria works properly
- [ ] All annotation features integrate smoothly with existing UI without impacting performance