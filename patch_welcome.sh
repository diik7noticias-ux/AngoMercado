sed -i 's/onNavigateLogin()/navigate("\/login")/g' src/components/WelcomeScreen.tsx
sed -i 's/onNavigateRegister()/navigate("\/register")/g' src/components/WelcomeScreen.tsx
sed -i 's/onNavigateLogin: () => void;/onNavigateLogin?: () => void;/g' src/components/WelcomeScreen.tsx
sed -i 's/onNavigateRegister: () => void;/onNavigateRegister?: () => void;/g' src/components/WelcomeScreen.tsx
