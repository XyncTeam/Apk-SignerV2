package com.xync.apksigner.helper;

import java.io.File;

public final class SigningConfig {

    public final File inputApk;
    public final File outputApk;
    public final File lineageFile;
    public final KeystoreHelper.Loaded rotationSigner;
    public final KeystoreHelper.Loaded protectionOwner;
    public final boolean v1, v2, v3, v31, v4;
    public final byte[] guardDexTemplate;

    private SigningConfig(Builder b) {
        this.inputApk = b.inputApk;
        this.outputApk = b.outputApk;
        this.lineageFile = b.lineageFile;
        this.rotationSigner = b.rotationSigner;
        this.protectionOwner = b.protectionOwner;
        this.v1 = b.v1;
        this.v2 = b.v2;
        this.v3 = b.v3;
        this.v31 = b.v31;
        this.v4 = b.v4;
        this.guardDexTemplate = b.guardDexTemplate == null ? null : b.guardDexTemplate.clone();
    }

    public static class Builder {
        private File inputApk, outputApk, lineageFile;
        private KeystoreHelper.Loaded rotationSigner, protectionOwner;
        private byte[] guardDexTemplate;
        private boolean v1 = true, v2 = true, v3 = true, v31 = false, v4 = true;

        public Builder input(File f)   { this.inputApk = f; return this; }
        public Builder output(File f)  { this.outputApk = f; return this; }
        public Builder lineage(File f) { this.lineageFile = f; return this; }
        public Builder rotationSigner(KeystoreHelper.Loaded signer) {
            this.rotationSigner = signer;
            return this;
        }
        public Builder v1(boolean b)   { this.v1 = b; return this; }
        public Builder v2(boolean b)   { this.v2 = b; return this; }
        public Builder v3(boolean b)   { this.v3 = b; return this; }
        public Builder v31(boolean b)  { this.v31 = b; return this; }
        public Builder v4(boolean b)   { this.v4 = b; return this; }

        public Builder protectionOwner(KeystoreHelper.Loaded owner) { this.protectionOwner = owner; return this; }

        public Builder antiResign(byte[] template) { this.guardDexTemplate = template; return this; }

        public SigningConfig build() { return new SigningConfig(this); }
    }
}
