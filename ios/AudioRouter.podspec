Pod::Spec.new do |s|
  s.name           = 'AudioRouter'
  s.version        = '1.0.0'
  s.summary        = 'Audio router module for managing audio devices'
  s.description    = 'A module for managing audio routing between speaker, earpiece, headphones and bluetooth devices'
  s.author         = ''
  s.homepage       = 'https://docs.expo.dev/modules/'
  s.platforms      = {
    :ios => '15.1',
    :tvos => '15.1'
  }
  s.source         = { git: '' }
  s.static_framework = true

  s.dependency 'ExpoModulesCore'

  # Swift/Objective-C compatibility
  s.pod_target_xcconfig = {
    'DEFINES_MODULE' => 'YES',
  }

  s.source_files = "**/*.{h,m,mm,swift,hpp,cpp}"
end
