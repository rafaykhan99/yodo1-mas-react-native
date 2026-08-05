#import "Yodo1MasInitGate.h"

static BOOL Yodo1MasInitGateInitialized = NO;
static NSMutableArray<Yodo1MasInitGateBlock> *Yodo1MasInitGateWaiters = nil;

@implementation Yodo1MasInitGate

+ (void)initialize {
  if (self == [Yodo1MasInitGate class]) {
    Yodo1MasInitGateWaiters = [NSMutableArray array];
  }
}

+ (BOOL)isInitialized {
  return Yodo1MasInitGateInitialized;
}

+ (void)markInitialized {
  Yodo1MasInitGateInitialized = YES;

  NSArray<Yodo1MasInitGateBlock> *waiters = [Yodo1MasInitGateWaiters copy];
  [Yodo1MasInitGateWaiters removeAllObjects];
  for (Yodo1MasInitGateBlock block in waiters) {
    block();
  }
}

+ (void)markUninitialized {
  Yodo1MasInitGateInitialized = NO;
}

+ (id)awaitInitialization:(Yodo1MasInitGateBlock)block {
  if (Yodo1MasInitGateInitialized) {
    block();
    return nil;
  }
  Yodo1MasInitGateBlock copied = [block copy];
  [Yodo1MasInitGateWaiters addObject:copied];
  return copied;
}

+ (void)cancel:(id)token {
  if (token == nil) {
    return;
  }
  [Yodo1MasInitGateWaiters removeObjectIdenticalTo:token];
}

@end
