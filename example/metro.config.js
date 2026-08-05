const path = require('path');
const { getDefaultConfig, mergeConfig } = require('@react-native/metro-config');

// The plugin is linked with `file:..`, so it lives outside this app's tree.
const root = path.resolve(__dirname, '..');

const escapeForRegExp = (value) => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/**
 * Metro config for consuming the plugin straight from source.
 * https://reactnative.dev/docs/metro
 *
 * @type {import('@react-native/metro-config').MetroConfig}
 */
const config = {
  // Let Metro see (and hot-reload) the plugin's own sources.
  watchFolders: [root],

  resolver: {
    // The plugin keeps its own dev copies of react/react-native for
    // typechecking. Metro must never load a second copy of them, so hide the
    // plugin's node_modules entirely — it has no runtime dependencies of its
    // own, only peer dependencies this app already provides.
    blockList: [new RegExp(`^${escapeForRegExp(path.join(root, 'node_modules'))}${escapeForRegExp(path.sep)}.*$`)],

    extraNodeModules: new Proxy(
      {},
      {
        get: (_target, name) => path.join(__dirname, 'node_modules', String(name)),
      }
    ),
  },
};

module.exports = mergeConfig(getDefaultConfig(__dirname), config);
