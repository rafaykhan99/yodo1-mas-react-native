#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

typedef void (^Yodo1MasInitGateBlock)(void);

/**
 * MAS rejects every ad request made before initialization succeeds. Banner
 * views can mount long before (or after) that happens, so they park a block
 * here and it runs the moment the SDK is ready — which is what lets a
 * `<Yodo1MasBanner />` be rendered without the app first having to sequence its
 * mount against initialization.
 */
@interface Yodo1MasInitGate : NSObject

@property (class, nonatomic, readonly, getter=isInitialized) BOOL initialized;

+ (void)markInitialized;
+ (void)markUninitialized;

/** Runs `block` immediately if the SDK is already up. Main thread only. */
+ (id)awaitInitialization:(Yodo1MasInitGateBlock)block;

/** `token` is the value returned by `awaitInitialization:`; may be nil. */
+ (void)cancel:(nullable id)token;

@end

NS_ASSUME_NONNULL_END
