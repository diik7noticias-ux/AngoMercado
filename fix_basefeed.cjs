const fs = require('fs');
let code = fs.readFileSync('src/components/feed/BaseFeedLayout.tsx', 'utf8');
code = code.replace(/<FullscreenGalleryModal\s*post=\{activeGalleryPost\}\s*/, '<FullscreenGalleryModal\n          mediaUrls={activeGalleryPost.mediaUrls}\n          isVideo={activeGalleryPost.isVideo}\n          ');
fs.writeFileSync('src/components/feed/BaseFeedLayout.tsx', code);
