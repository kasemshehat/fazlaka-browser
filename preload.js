'use strict';
const { contextBridge, ipcRenderer } = require('electron');

// الجسر الآمن بين الواجهة والجزء اللي بيشتغل في النظام
contextBridge.exposeInMainWorld('fazlaka', {
  aiChain: (payload) => ipcRenderer.invoke('fazlaka:ai-chain', payload),
  aiLocalStatus: () => ipcRenderer.invoke('fazlaka:ai-local-status'),
  aiKeysStatus: () => ipcRenderer.invoke('fazlaka:ai-keys-status'),
  aiKeysSet: (payload) => ipcRenderer.invoke('fazlaka:ai-keys-set', payload),
  openExternal: (url) => ipcRenderer.invoke('fazlaka:open-external', url),
  adblock: (payload) => ipcRenderer.invoke('fazlaka:adblock', payload),
  prayerTimes: (payload) => ipcRenderer.invoke('fazlaka:prayer-times', payload),
  update: {
    state: () => ipcRenderer.invoke('fazlaka:update-state'),
    check: () => ipcRenderer.invoke('fazlaka:update-check'),
    install: () => ipcRenderer.invoke('fazlaka:update-install'),
    restart: () => ipcRenderer.invoke('fazlaka:update-restart'),
    openPage: () => ipcRenderer.invoke('fazlaka:update-open-page'),
    onState: (cb) => { ipcRenderer.on('fazlaka:update-state', (_e, s) => cb(s)); }
  },
  onOpenInNewTab: (cb) => {
    ipcRenderer.on('fazlaka:open-in-new-tab', (_event, url) => cb(url));
  },
  versions: {
    electron: process.versions.electron,
    chrome: process.versions.chrome,
    node: process.versions.node
  }
});
