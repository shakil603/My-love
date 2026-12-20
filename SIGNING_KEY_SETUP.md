# Signing key → GitHub Secrets (এক বারের কাজ)

এই কাজটা শুধু রিপোর মালিক করতে পারেন (ফোন থেকেই হয়):

1. ব্রাউজারে খুলুন: **github.com/shakil603/My-love/settings/secrets/actions**
2. **New repository secret** চাপুন
3. Name: `SIGNING_KEYSTORE`
4. Secret: এই রিপোর `SIGNING_KEY_BASE64.txt` ফাইলটা খুলে পুরো লেখাটা কপি করে এখানে পেস্ট করুন
5. **Add secret** চাপুন

ব্যস! এরপর আমাকে বলুন "সিক্রেট যোগ করেছি" — আমি রিপো থেকে
`app/debug.keystore` আর `SIGNING_KEY_BASE64.txt` মুছে দেব।
তখন থেকে key শুধু Secrets-এ লুকানো থাকবে, আর সব আপডেট আগের মতোই
সরাসরি ইনস্টল হবে (সিগনেচার একই থাকছে)।
