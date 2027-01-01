import XCTest

/// Uses Solace like a person does, with the real storage and Keychain, and keeps a picture of each screen.
final class ScreenTests: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() { continueAfterFailure = false }

    private func picture(_ name: String) {
        let picture = XCTAttachment(screenshot: app.screenshot())
        picture.name = name
        picture.lifetime = .keepAlways
        add(picture)
    }

    private func type(_ text: String, into field: String) {
        let field = app.textFields[field]
        XCTAssertTrue(field.waitForExistence(timeout: 10))
        field.tap()
        field.typeText(text)
    }

    func testRulesExceptionsAndNumberTest() {
        app.launchArguments = ["-AppleLanguages", "(en-GB)", "-AppleLocale", "en_GB"]
        app.launch()
        XCTAssertTrue(app.buttons["Save regions"].waitForExistence(timeout: 30))
        picture("1-regions")
        app.buttons["Save regions"].tap()

        XCTAssertTrue(app.staticTexts["No rules yet"].waitForExistence(timeout: 10))
        picture("2-first-start")
        app.buttons["Add rule"].tap()
        type("07700900123", into: "Phone number")
        picture("3-new-rule")
        app.buttons["Save rule"].tap()
        XCTAssertTrue(app.staticTexts["07700900123"].waitForExistence(timeout: 10))

        app.buttons["Add rule"].tap()
        app.buttons["Starts with"].tap()
        type("0845", into: "First digits")
        app.buttons["Save rule"].tap()
        XCTAssertTrue(app.staticTexts.containing(NSPredicate(format: "label CONTAINS 'up to'")).firstMatch.waitForExistence(timeout: 5),
                      "A rule that is too wide must say so")
        picture("4-too-wide")
        type("1", into: "First digits")
        app.buttons["Save rule"].tap()
        XCTAssertTrue(app.staticTexts["08451"].waitForExistence(timeout: 10))
        picture("5-rules")

        app.tabBars.buttons["Exceptions"].tap()
        app.buttons["Add exception"].tap()
        type("08451234567", into: "Phone number")
        app.buttons["Save exception"].tap()
        XCTAssertTrue(app.staticTexts["08451234567"].waitForExistence(timeout: 10))
        picture("6-exceptions")

        // The rules must still be there after a restart.
        app.terminate()
        app.launch()
        XCTAssertTrue(app.staticTexts["07700900123"].waitForExistence(timeout: 20))

        app.tabBars.buttons["Settings"].tap()
        picture("7-settings")
        app.buttons["Test a number"].tap()
        type("08451234567", into: "Phone number")
        XCTAssertTrue(app.staticTexts["Rings: 08451234567 is an exception"].waitForExistence(timeout: 5))
        picture("8-number-test")
    }
}
