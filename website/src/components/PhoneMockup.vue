<template>
  <div class="phone-mockup">
    <div class="phone-frame">
      <div class="phone-notch"></div>
      <div class="phone-screen">
        <slot></slot>
      </div>
    </div>
  </div>
</template>

<style scoped>
.phone-mockup {
  display: flex;
  justify-content: center;
}

.phone-frame {
  position: relative;
  width: 260px;
  height: 520px;
  background: #1a1a2e;
  border-radius: 36px;
  padding: 12px;
  box-shadow: 0 25px 80px rgba(0, 0, 0, 0.5), 0 0 0 1px rgba(255, 255, 255, 0.08);
}

.phone-notch {
  position: absolute;
  top: 12px;
  left: 50%;
  transform: translateX(-50%);
  width: 80px;
  height: 24px;
  background: #0a0a0f;
  border-radius: 12px;
  z-index: 2;
}

.phone-screen {
  width: 100%;
  height: 100%;
  background: #0f0f1a;
  border-radius: 26px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

@media (max-width: 768px) {
  .phone-frame {
    width: 200px;
    height: 400px;
    border-radius: 28px;
    padding: 10px;
  }

  .phone-screen {
    border-radius: 20px;
  }
}
</style>
