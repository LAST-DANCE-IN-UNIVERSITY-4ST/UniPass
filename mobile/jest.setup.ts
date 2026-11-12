// Native modules the screens import are replaced by small stand-ins so the logic and the screens run in Node.
jest.mock("@react-native-async-storage/async-storage", () =>
  require("@react-native-async-storage/async-storage/jest/async-storage-mock"),
)
// The icon font is a native asset; a plain Text stands in for every icon in Node.
jest.mock("@expo/vector-icons", () => {
  const { Text } = require("react-native")
  const { createElement } = require("react")
  return { AntDesign: ({ name }: { name: string }) => createElement(Text, null, name) }
})
