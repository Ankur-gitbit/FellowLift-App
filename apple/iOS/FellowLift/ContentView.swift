import SwiftUI
import WebKit
import AuthenticationServices

struct ContentView: UIViewRepresentable {
    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> WKWebView {
        let cfg = WKWebViewConfiguration()
        cfg.userContentController.add(context.coordinator, name: "fellowliftSave")
        cfg.userContentController.add(context.coordinator, name: "fellowliftAppleSignIn")
        cfg.allowsInlineMediaPlayback = true

        let wv = WKWebView(frame: .zero, configuration: cfg)
        context.coordinator.setWebView(wv)
        wv.navigationDelegate = context.coordinator
        wv.isOpaque = false
        wv.backgroundColor = UIColor(red: 0.03, green: 0.04, blue: 0.08, alpha: 1.0)
        wv.scrollView.contentInsetAdjustmentBehavior = .never

        if let webDir = Bundle.main.resourceURL?.appendingPathComponent("web") {
            let indexURL = webDir.appendingPathComponent("index.html")
            wv.loadFileURL(indexURL, allowingReadAccessTo: webDir)
        }
        return wv
    }

    func updateUIView(_ uiView: WKWebView, context: Context) {}

    final class Coordinator: NSObject, WKNavigationDelegate, WKScriptMessageHandler, ASAuthorizationControllerDelegate {
        private weak var webView: WKWebView?
        func setWebView(_ wv: WKWebView) { self.webView = wv }

        func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
            if message.name == "fellowliftAppleSignIn" {
                // App Store Guideline 4.8: native Sign in with Apple
                let req = ASAuthorizationAppleIDProvider().createRequest()
                req.requestedScopes = [.fullName, .email]
                let ctrl = ASAuthorizationController(authorizationRequests: [req])
                ctrl.delegate = self
                ctrl.performRequests()
                return
            }
            guard message.name == "fellowliftSave",
                  let body = message.body as? [String: Any],
                  let name = body["name"] as? String,
                  let b64 = body["base64"] as? String,
                  let data = Data(base64Encoded: b64) else { return }

            let rawBase = URL(fileURLWithPath: name).lastPathComponent
            let safeName = (rawBase.isEmpty || rawBase.hasPrefix(".")) ? "FellowLift_Export" : rawBase
            let tmp = FileManager.default.temporaryDirectory.appendingPathComponent(safeName)
            try? data.write(to: tmp)
            DispatchQueue.main.async {
                guard let scene = UIApplication.shared.connectedScenes.first as? UIWindowScene,
                      let root = scene.windows.first?.rootViewController else { return }
                let vc = UIActivityViewController(activityItems: [tmp], applicationActivities: nil)
                root.present(vc, animated: true)
            }
        }

        func webView(_ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            if let url = navigationAction.request.url,
               let scheme = url.scheme?.lowercased(),
               (scheme == "http" || scheme == "https" || scheme == "mailto"),
               navigationAction.navigationType == .linkActivated {
                UIApplication.shared.open(url)
                decisionHandler(.cancel)
                return
            }
            decisionHandler(.allow)
        }

        func authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization authorization: ASAuthorization) {
            guard let cred = authorization.credential as? ASAuthorizationAppleIDCredential else { return }
            let safeEmail = (cred.email ?? "").replacingOccurrences(of: "'", with: "")
            let uid = cred.user.replacingOccurrences(of: "'", with: "")
            let js = "window.dispatchEvent(new CustomEvent('fellowlift-apple-signin',{detail:{uid:'\(uid)',email:'\(safeEmail)'}}));"
            DispatchQueue.main.async { self.webView?.evaluateJavaScript(js, completionHandler: nil) }
        }
    }
}
