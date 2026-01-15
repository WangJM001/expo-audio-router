// Reexport the native module. On web, it will be resolved to AudioRouterModule.web.ts
// and on native platforms to AudioRouterModule.ts
export { default } from './AudioRouterModule';
export { default as AudioRouterView } from './AudioRouterView';
export * from  './AudioRouter.types';
