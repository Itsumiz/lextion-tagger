stonecutter active "26.4"

stonecutter parameters {
    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    swaps["minecraft"] = "\"${current.version}\";"

    constants["release"] = properties["mod.id"] != "lextion-tagger"
}
