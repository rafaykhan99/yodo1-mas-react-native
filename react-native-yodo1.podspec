require "json"

package = JSON.parse(File.read(File.join(__dir__, "package.json")))

# The MAS pod is configurable the same way the Android artifact is, so an app
# can trade the full mediation bundle for a slimmer edition:
#
#   YODO1_MAS_POD=Yodo1MasLite YODO1_MAS_VERSION=4.18.1 pod install
#
# Yodo1MasFull depends on Yodo1MasCore, which is the only pod this plugin
# actually compiles against.
mas_pod = ENV["YODO1_MAS_POD"] || "Yodo1MasFull"
mas_version = ENV["YODO1_MAS_VERSION"] || "4.18.1"

Pod::Spec.new do |s|
  s.name         = "react-native-yodo1"
  s.version      = package["version"]
  s.summary      = package["description"]
  s.homepage     = package["homepage"]
  s.license      = package["license"]
  s.authors      = { package["author"]["name"] => package["author"]["email"] }

  s.platforms    = { :ios => min_ios_version_supported }
  s.source       = { :git => package["repository"]["url"].sub(/\Agit\+/, ""), :tag => "v#{s.version}" }

  s.source_files = "ios/**/*.{h,m,mm}"

  s.dependency mas_pod, mas_version

  # MAS ships as a static xcframework and needs -ObjC so its category-based
  # mediation adapters survive the link.
  s.pod_target_xcconfig = {
    "OTHER_LDFLAGS" => "-ObjC",
    "DEFINES_MODULE" => "YES"
  }

  install_modules_dependencies(s)
end
